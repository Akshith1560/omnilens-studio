package studio.omnilens.engine;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.camera2.*;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.util.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.*;

public final class Capture extends Activity implements SurfaceHolder.Callback {
    private final JpegRotation rotation=new JpegRotation();
    private OrientationEventListener orientation;
    private CameraDevice device;
    private Guide guide;
    private boolean macro,saving;
    private int sensorISO;
    private long shutter;
    private SeekBar focus;
    private float lensLimit;
    private boolean manualFocus;
    private void focusMode(boolean enabled){
        manualFocus=enabled;
        focus.setVisibility(enabled?View.VISIBLE:View.GONE);
    }
    private void toggleFocus(){
        if(manualFocus){focusMode(false);repeat();return;}
        Float limit=caps.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
        int[] modes=caps.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
        boolean off=false;
        if(modes!=null)for(int mode:modes)if(mode==CaptureRequest.CONTROL_AF_MODE_OFF)off=true;
        if(!off||limit==null||!Float.isFinite(limit)||limit<=0||
           !caps.getAvailableCaptureRequestKeys().contains(CaptureRequest.LENS_FOCUS_DISTANCE)){
            info.setText("Manual focus unavailable on this camera");return;
        }
        macro=false;lensLimit=limit;focusMode(true);repeat();
        Toast.makeText(this,"Focus slider • left for far, right for near",Toast.LENGTH_LONG).show();
    }
    private SeekBar exposure;
    private Button resetEv;
    private EvRange ev=new EvRange(0,0,0,0);
    private void configureEv(){
        Range<Integer> range=caps.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE);
        Rational step=caps.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP);
        ev=range==null||step==null?new EvRange(0,0,0,0):
            new EvRange(range.getLower(),range.getUpper(),step.getNumerator(),step.getDenominator());
        compensation=ev.clamp(compensation);
        exposure.setMax(ev.max-ev.min);
        exposure.setProgress(ev.progress(compensation));
    }
    private void setEv(int index){
        if(sensorISO!=0||!ev.supported())return;
        compensation=ev.clamp(index);
        exposure.setProgress(ev.progress(compensation));
        repeat();
    }
    private Button aeLock;
    private Spinner selector(LinearLayout box,String title,List<String> labels,int current){
        Spinner picker=new Spinner(this);
        picker.setContentDescription(title);
        picker.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,labels));
        picker.setSelection(Math.max(0,current));
        box.addView(picker,-1,-2);
        return picker;
    }
    private void manualExposure(){
        int[] capabilities=caps.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
        boolean supported=false;
        if(capabilities!=null)for(int c:capabilities)
            if(c==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)supported=true;
        Range<Integer> iso=caps.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
        Range<Long> time=caps.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);
        Long frame=caps.get(CameraCharacteristics.SENSOR_INFO_MAX_FRAME_DURATION);
        if(!supported||iso==null||time==null||frame==null){
            info.setText("Manual exposure unavailable");return;
        }
        ExposureSteps steps=new ExposureSteps(iso.getLower(),iso.getUpper(),time.getLower(),time.getUpper(),frame);
        if(steps.times.isEmpty()){info.setText("No supported shutter speeds");return;}
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        ArrayList<String> sensitivities=new ArrayList<>(),speeds=new ArrayList<>();
        for(int i:steps.iso)sensitivities.add("ISO "+i);
        for(long t:steps.times)speeds.add(ExposureSteps.label(t));
        Spinner sensitivity=selector(box,"ISO",sensitivities,steps.iso.indexOf(sensorISO==0?100:sensorISO));
        Spinner speed=selector(box,"Shutter speed",speeds,steps.times.indexOf(sensorISO==0?8000000L:shutter));
        new android.app.AlertDialog.Builder(this).setTitle("Manual exposure")
            .setMessage("Preview stops at 1/15 s. Longer exposures apply to the saved photo. Keep the camera still.")
            .setView(box).setNegativeButton("Cancel",null)
            .setNeutralButton("Auto exposure",(d,i)->{sensorISO=0;shutter=0;locked=false;repeat();})
            .setPositiveButton("Apply",(d,i)->{
                sensorISO=steps.iso.get(sensitivity.getSelectedItemPosition());
                shutter=steps.times.get(speed.getSelectedItemPosition());
                macro=false;locked=false;repeat();
            }).show();
    }
    private int balance=WhiteBalance.DEFAULT;
    private void chooseBalance(){
        boolean lock=Boolean.TRUE.equals(caps.get(CameraCharacteristics.CONTROL_AWB_LOCK_AVAILABLE))
            &&caps.getAvailableCaptureRequestKeys().contains(CaptureRequest.CONTROL_AWB_LOCK);
        ArrayList<Integer> options=WhiteBalance.options(
            caps.get(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES),lock);
        if(options.size()==1||!caps.getAvailableCaptureRequestKeys().contains(CaptureRequest.CONTROL_AWB_MODE)){
            info.setText("Only automatic white balance available");return;
        }
        String[] labels=new String[options.size()];
        for(int i=0;i<labels.length;i++)labels[i]=WhiteBalance.label(options.get(i));
        new android.app.AlertDialog.Builder(this).setTitle("White balance")
            .setSingleChoiceItems(labels,options.indexOf(balance),(dialog,index)->{
                dialog.dismiss();
                balance=options.get(index);
                repeat();
            }).setNegativeButton("Cancel",null).show();
    }
    private void settings(){
        guide.cancel();
        if(caps==null||taking)return;
        String[] choices={"Automatic","Close focus • 24 fps preview","ISO 100 • 1/125 s","ISO 400 • 1/250 s","ISO 800 • 1/500 s","Choose reference","Clear reference","Recover pending JPEG",guide.speakingEnabled()?"Disable voice coach":"Enable voice coach",guide.meterEnabled?"Hide preview RGB meter":"Show preview RGB meter",manualFocus?"Restore autofocus":"Manual focus","Focus peaking","ISO and shutter speed","White balance",guide.pinned()?"Clear camera angle":"Pin camera angle"};
        new android.app.AlertDialog.Builder(this).setTitle("Capture controls").setItems(choices,(dialog,item)->{
            if(item==5){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),44);return;}
            if(item==14){guide.toggleTarget();return;}
            if(item==13){chooseBalance();return;}
            if(item==12){manualExposure();return;}
            if(item==10){toggleFocus();return;}
            if(item==11){
                new android.app.AlertDialog.Builder(this).setTitle("Focus peaking • preview edges")
                    .setSingleChoiceItems(new String[]{"Off","Red","Cyan","Yellow"},guide.peaking,(d,i)->{
                        guide.setPeaking(i);d.dismiss();
                    }).show();
                return;
            }
            if(item==9){guide.toggleMeter();return;}
            if(item==8){guide.toggleVoice();return;}
            if(item==7){chooseRecovery();return;}
            if(item==6){cancelImport();look=null;guide.set(null);return;}
            if(item==1){
                int[] af=caps.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
                Range<Integer>[] rates=caps.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
                boolean near=false,fps=false;
                if(af!=null)for(int mode:af)if(mode==CaptureRequest.CONTROL_AF_MODE_MACRO)near=true;
                if(rates!=null)for(Range<Integer> r:rates)if(r.getLower()==24&&r.getUpper()==24)fps=true;
                if(!near||!fps){info.setText("Macro + fixed 24 fps unavailable on this camera");return;}
            }
            int iso=0;long time=0;
            if(item>=2){
                int[] capabilities=caps.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
                boolean manual=false;
                for(int c:capabilities)if(c==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)manual=true;
                Range<Integer> sensitivity=caps.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
                Range<Long> times=caps.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);
                iso=new int[]{100,400,800}[item-2];time=1000000000L/new int[]{125,250,500}[item-2];
                if(!manual||sensitivity==null||times==null||!sensitivity.contains(iso)||!times.contains(time)){info.setText("Manual setting unavailable");return;}
            }
            if(item==0){balance=WhiteBalance.DEFAULT;compensation=0;exposure.setProgress(ev.progress(0));}
            if(item<2)focusMode(false);
            macro=item==1;sensorISO=iso;shutter=time;locked=false;repeat();
        }).show();
    }
    protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req!=44||result!=RESULT_OK||data==null||data.getData()==null)return;
        loadGuide(data.getData(),null);
    }
    private double[] look;
    private volatile int importGeneration;
    private final ReferenceImports references=new ReferenceImports();
    private boolean loading;
    private void cancelImport(){
        importGeneration++;
        references.cancel();
        loading=false;
    }
    private final ExecutorService imports=Executors.newSingleThreadExecutor();
    private void loadGuide(Uri local,String link){
        cancelImport();
        int request=importGeneration;
        guide.cancel();
        Toast.makeText(this,"Loading reference…",Toast.LENGTH_SHORT).show();
        loading=true;
        references.replace(()->{
            try{
                if(request!=importGeneration)return;
                byte[] pin=local==null?PinImage.fetch(link,()->request!=importGeneration):null;
                Bitmap image=references.decode(()->request!=importGeneration,edge->{
                    ImageDecoder.Source src=local!=null?ImageDecoder.createSource(getContentResolver(),local):
                        ImageDecoder.createSource(ByteBuffer.wrap(pin));
                    return ImageDecoder.decodeBitmap(src,(d,i,s)->{
                        if(request!=importGeneration)throw new CancellationException();
                        d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                        int w=i.getSize().getWidth(),h=i.getSize().getHeight();
                        double scale=Math.min(1,(double)edge/Math.max(w,h));
                        d.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
                    });
                });
                if(request!=importGeneration){image.recycle();return;}
                double[] profile=LookSample.extract(image);
                ui.post(()->{
                    if(isDestroyed()||isFinishing()||importGeneration!=request){image.recycle();return;}
                    loading=false;look=profile;guide.set(image);
                    if(active)overlayMenu();
                });
            }catch(Exception|OutOfMemoryError error){
                ui.post(()->{if(importGeneration!=request||isDestroyed()||isFinishing())return;
                    loading=false;Toast.makeText(this,"Can't load this reference. Try a saved image from Gallery.",Toast.LENGTH_LONG).show();});
            }
        });
    }
    private android.app.AlertDialog referenceMenu;
    private void overlayMenu(){
        if(referenceMenu!=null&&referenceMenu.isShowing())referenceMenu.dismiss();
        guide.cancel();
        String[] items=guide.loaded()?new String[]{"Gallery","Paste Pinterest link","Photo overlay","Outline","AI person only","Split compare",guide.mirrored()?"Undo mirror":"Mirror reference","Clear overlay",guide.locked()?"Unlock position":"Lock position","Reset position","AI silhouette","Outline color"}:
            new String[]{"Gallery","Paste Pinterest link"};
        android.app.AlertDialog.Builder dialog=new android.app.AlertDialog.Builder(this).setTitle("Camera overlay")
            .setNeutralButton("Ratio • "+FrameWindow.LABELS[guide.window.preset],(button,which)->
                new android.app.AlertDialog.Builder(this).setTitle("Frame guide • full JPEG retained")
                    .setSingleChoiceItems(FrameWindow.LABELS,guide.window.preset,(choice,index)->{
                        guide.selectRatio(index);lines.invalidate();choice.dismiss();
                    }).setNegativeButton("Cancel",null).show());
        if(loading){
            int current=importGeneration;
            dialog.setTitle("Loading reference…").setPositiveButton("Cancel import",(button,which)->{
                if(current==importGeneration&&loading){
                    cancelImport();
                    Toast.makeText(this,"Import cancelled",Toast.LENGTH_SHORT).show();
                }
            });
        }
        if(guide.loaded()&&!guide.split()){
            SeekBar opacity=new SeekBar(this);
            opacity.setMax(100);opacity.setProgress(guide.opacity());opacity.setContentDescription("Overlay opacity");
            opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar b){}
                public void onStopTrackingTouch(SeekBar b){}
                public void onProgressChanged(SeekBar b,int n,boolean user){guide.opacity(n);}
            });
            LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
            TextView label=new TextView(this);label.setText("    Overlay opacity");box.addView(label);box.addView(opacity);
            dialog.setView(box);
        }
        referenceMenu=dialog.setItems(items,(d,index)->{
            if(index==0)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),44);
            else if(index==1){
                EditText link=new EditText(this);link.setMaxLines(4);link.setHint("https://pin.it/…");
                new android.app.AlertDialog.Builder(this).setTitle("Public Pinterest link")
                    .setMessage("Paste a share message with one public Pin link or an i.pinimg.com image URL. For private pins, use Gallery.")
                    .setView(link).setNegativeButton("Cancel",null)
                    .setPositiveButton("Load",(v,i)->loadGuide(null,link.getText().toString())).show();
            }else if(index==5)guide.compare(this,imports);
            else if(index==6)guide.mirror();
            else if(index==7){cancelImport();look=null;guide.set(null);}
            else if(index==8){
                guide.toggleLock();
                Toast.makeText(this,guide.locked()?"Reference position locked":"Pinch to resize • twist to rotate • drag to pan",Toast.LENGTH_SHORT).show();
            }else if(index==9)guide.resetFrame();
            else if(index==11)guide.chooseInk(this,imports);
            else guide.style(this,index==10?4:index-2,imports);
        }).setNegativeButton("Done",null).show();
    }
    private CameraCaptureSession session;
    private ImageReader reader;
    private SurfaceView finder;
    private View lines;
    private boolean grid=true;
    private FrameLayout stage;
    private TextView info;
    private CameraCharacteristics caps;
    private Size preview;
    private String id;
    private int generation, compensation;
    private boolean active, opening, taking, torch, locked;
    private float zoom=1f, max=1f;
    private LinearLayout zooms;
    private void configureZoom(){
        while(zooms.getChildCount()>1)zooms.removeViewAt(1);
        zoom=Zoom.limit(zoom,max);
        for(float z:Zoom.presets(max)){
            control(zooms,z+"×",v->{
                if(taking||session==null||zoom==z)return;
                guide.invalidateFraming();
                zoom=z;
                repeat();
            }).setTag(z);
        }
        highlightZoom();
    }
    private void highlightZoom(){
        for(int i=1;i<zooms.getChildCount();i++){
            View button=zooms.getChildAt(i);
            boolean selected=Float.valueOf(zoom).equals(button.getTag());
            button.setSelected(selected);
            button.setBackgroundColor(selected?0xffff672e:0xff30343b);
            ((Button)button).setTextColor(selected?Color.BLACK:Color.WHITE);
        }
    }
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final ExecutorService io=Executors.newSingleThreadExecutor();

    private Button control(LinearLayout row,String text, View.OnClickListener action) {
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);
        b.setTextSize(14);b.setPadding(0,0,0,0);b.setOnClickListener(action);
        row.addView(b,new LinearLayout.LayoutParams(0,-2,1));return b;
    }
    private LinearLayout row(LinearLayout parent){
        LinearLayout row=new LinearLayout(this);parent.addView(row,-1,-2);return row;
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        orientation=new OrientationEventListener(this){
            @Override public void onOrientationChanged(int degrees){
                if(active)rotation.update(degrees);
            }
        };
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(12,i.getSystemWindowInsetTop(),12,i.getSystemWindowInsetBottom());return i;});
        info=new TextView(this);info.setGravity(Gravity.CENTER);info.setText("Opening rear camera…");
        info.setPadding(0,24,0,24);root.addView(info,-1,-2);
        stage=new FrameLayout(this);root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        finder=new SurfaceView(this);stage.addView(finder);
        lines=new View(this){
            final Paint pen=new Paint();
            protected void onDraw(Canvas c){
                float w=getWidth(),h=getHeight();
                float x=w*guide.window.insetX,y=h*guide.window.insetY;
                pen.setStyle(Paint.Style.FILL);pen.setColor(0xaa000000);
                c.drawRect(0,0,x,h,pen);c.drawRect(w-x,0,w,h,pen);
                c.drawRect(x,0,w-x,y,pen);c.drawRect(x,h-y,w-x,h,pen);
                pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(2);pen.setColor(0x99ffffff);
                if(guide.window.preset!=0)c.drawRect(x,y,w-x,h-y,pen);
                if(grid)for(int i=1;i<=2;i++){
                    float col=x+(w-2*x)*i/3,row=y+(h-2*y)*i/3;
                    c.drawLine(col,y,col,h-y,pen);c.drawLine(x,row,w-x,row,pen);
                }
            }
        };
        guide=new Guide(this,stage,finder);stage.addView(lines,stage.getChildCount()-1);finder.getHolder().addCallback(this);
        stage.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->fit());
        LinearLayout tools=row(root);
        control(tools,"Grid",v->{grid=!grid;lines.invalidate();});
        control(tools,"Light",v->{if(caps!=null&&Boolean.TRUE.equals(caps.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))){torch=!torch;repeat();}else info.setText("Light unavailable");});
        aeLock=control(tools,"AE lock",v->{if(caps!=null&&Boolean.TRUE.equals(caps.get(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE))){locked=!locked;repeat();}else info.setText("Exposure lock unavailable");});
        guide.bind(control(tools,"Auto shot",null),this::shoot);
        zooms=row(root);
        control(zooms,"Overlay",v->overlayMenu());
        configureZoom();
        focus=new SeekBar(this);focus.setMax(100);focus.setProgress(50);
        focus.setContentDescription("Manual focus from far to near");
        root.addView(focus,-1,-2);focusMode(false);
        focus.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){}
            public void onProgressChanged(SeekBar bar,int value,boolean user){
                if(user&&manualFocus)repeat();
            }
        });
        exposure=new SeekBar(this);exposure.setContentDescription("Exposure compensation");
        LinearLayout evRow=row(root);
        exposure.setEnabled(false);
        evRow.addView(exposure,new LinearLayout.LayoutParams(0,-2,3));
        resetEv=control(evRow,"0 EV",v->setEv(0));
        resetEv.setContentDescription("Reset exposure compensation to zero");
        resetEv.setEnabled(false);
        exposure.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int p,boolean user){
                if(user)setEv(ev.fromProgress(p));
            }
        });
        LinearLayout actions=row(root);
        control(actions,"Pro",v->settings());
        control(actions,"Studio",v->{if(!taking)finish();});
        control(actions,"Capture",v->shoot()).setBackgroundColor(0xffff672e);
        setContentView(root);
        if(!allowed())requestPermissions(new String[]{android.Manifest.permission.CAMERA},1);
    }
    private boolean allowed(){return checkSelfPermission(android.Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED;}
    public void onRequestPermissionsResult(int code,String[] names,int[] grants){
        if(allowed())open();else fail("Camera permission required for capture");
    }
    protected void onResume(){super.onResume();
        rotation.reset();
        active=true;
        if(orientation.canDetectOrientation())orientation.enable();
        guide.start();open();
        if(interrupted){
            interrupted=false;
            Toast.makeText(this,"Capture interrupted before the photo arrived • please retry",Toast.LENGTH_LONG).show();
        }
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        // Dialogs and system overlays can cover the camera without pausing it.
        if(!focused&&guide!=null)guide.invalidateFraming();
    }
    protected void onPause(){active=false;orientation.disable();guide.stop();close();if(!saving)taking=false;super.onPause();}
    protected void onDestroy(){cancelImport();references.close();guide.closeJob();imports.shutdownNow();io.shutdown();super.onDestroy();}
    public void surfaceCreated(SurfaceHolder h){open();}
    public void surfaceChanged(SurfaceHolder h,int fmt,int w,int height){open();}
    public void surfaceDestroyed(SurfaceHolder h){close();}
    private final CaptureWait awaiting=new CaptureWait();
    private Runnable deadline;
    private boolean interrupted;
    private void clearDeadline(){
        if(deadline!=null)ui.removeCallbacks(deadline);
        deadline=null;
    }
    private void close(){
        clearDeadline();
        // An image can be queued before the main thread receives its callback.
        if(reader!=null&&awaiting.waiting())receive(reader);
        if(awaiting.finish()){taking=false;interrupted=true;}
        generation++;opening=false;
        if(session!=null)session.close();session=null;
        if(device!=null)device.close();device=null;
        if(reader!=null)reader.close();reader=null;
    }
    private void fail(String message){close();if(saving)return;Toast.makeText(this,message,Toast.LENGTH_LONG).show();finish();}
    private void fit(){
        if(preview==null||stage.getWidth()==0||stage.getHeight()==0)return;
        float scale=Math.min(stage.getWidth()/(float)preview.getHeight(),stage.getHeight()/(float)preview.getWidth());
        guide.fit(Math.round(preview.getHeight()*scale),Math.round(preview.getWidth()*scale));
        for(View v:new View[]{finder,lines}) v.setLayoutParams(new FrameLayout.LayoutParams(
            Math.round(preview.getHeight()*scale),Math.round(preview.getWidth()*scale),Gravity.CENTER));
    }
    private void open(){
        if(saving||!active||opening||device!=null||!allowed()||!finder.getHolder().getSurface().isValid())return;
        opening=true;int token=++generation;
        try{
            CameraManager manager=getSystemService(CameraManager.class);
            for(String candidate:manager.getCameraIdList()){
                CameraCharacteristics c=manager.getCameraCharacteristics(candidate);
                if(c.get(CameraCharacteristics.LENS_FACING)==CameraCharacteristics.LENS_FACING_BACK){id=candidate;caps=c;break;}
            }
            if(id==null){fail("Rear camera unavailable");return;}
            configureEv();
            Float hw=caps.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
            max=Zoom.limit(2,hw==null?1:hw);
            if(Build.VERSION.SDK_INT>=30){
                Range<Float> range=caps.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE);
                if(range!=null)max=Zoom.limit(max,range.getUpper());
            }
            configureZoom();
            StreamConfigurationMap map=caps.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            Size jpeg=Collections.max(Arrays.asList(map.getOutputSizes(ImageFormat.JPEG)),Comparator.comparingLong(s->(long)s.getWidth()*s.getHeight()));
            double ratio=jpeg.getWidth()/(double)jpeg.getHeight();
            preview=Collections.min(Arrays.asList(map.getOutputSizes(SurfaceHolder.class)),Comparator.comparingDouble(s->
                (s.getWidth()>1920||s.getHeight()>1080?100:0)+Math.abs(s.getWidth()/(double)s.getHeight()-ratio)*10+Math.abs(s.getWidth()-1280)/3000.));
            finder.getHolder().setFixedSize(preview.getWidth(),preview.getHeight());fit();
            reader=ImageReader.newInstance(jpeg.getWidth(),jpeg.getHeight(),ImageFormat.JPEG,2);
            reader.setOnImageAvailableListener(r->{if(token==generation)receive(r);},ui);
            manager.openCamera(id,new CameraDevice.StateCallback(){
                public void onOpened(CameraDevice cam){
                    if(token!=generation){cam.close();return;}
                    device=cam;
                    try{
                        cam.createCaptureSession(Arrays.asList(finder.getHolder().getSurface(),reader.getSurface()),new CameraCaptureSession.StateCallback(){
                            public void onConfigured(CameraCaptureSession s){if(token!=generation){s.close();return;}session=s;repeat();}
                            public void onConfigureFailed(CameraCaptureSession s){if(token==generation)fail("Unsupported camera stream combination");}
                        },ui);
                    }catch(Exception ex){fail("Preview unavailable");}
                }
                public void onDisconnected(CameraDevice cam){cam.close();if(token==generation)fail("Camera disconnected");}
                public void onError(CameraDevice cam,int err){cam.close();if(token==generation)fail("Camera error "+err);}
            },ui);
        }catch(Exception e){fail("Camera unavailable");}
    }
    private CaptureRequest request(boolean still)throws Exception{
        CaptureRequest.Builder b=device.createCaptureRequest(still?CameraDevice.TEMPLATE_STILL_CAPTURE:CameraDevice.TEMPLATE_PREVIEW);
        b.addTarget(still?reader.getSurface():finder.getHolder().getSurface());
        zoom=Zoom.limit(zoom,max);
        if(Build.VERSION.SDK_INT>=30&&caps.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)!=null){
            b.set(CaptureRequest.CONTROL_ZOOM_RATIO,zoom);
        }else{
            Rect rect=new Rect(caps.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE));
            rect.inset(Zoom.inset(rect.width(),zoom),Zoom.inset(rect.height(),zoom));
            b.set(CaptureRequest.SCALER_CROP_REGION,rect);
        }
        if(balance!=WhiteBalance.DEFAULT){
            b.set(CaptureRequest.CONTROL_AWB_MODE,WhiteBalance.mode(balance));
            if(balance==WhiteBalance.LOCK)b.set(CaptureRequest.CONTROL_AWB_LOCK,true);
        }
        if(ev.supported()&&sensorISO==0)b.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION,compensation);
        if(manualFocus){
            b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_OFF);
            b.set(CaptureRequest.LENS_FOCUS_DISTANCE,FocusAssist.distance(lensLimit,focus.getProgress()));
        }else if(macro){
            b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_MACRO);
            b.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,new Range<Integer>(24,24));
        }
        if(sensorISO!=0){
            b.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_OFF);
            b.set(CaptureRequest.SENSOR_SENSITIVITY,sensorISO);
            b.set(CaptureRequest.SENSOR_EXPOSURE_TIME,ExposureSteps.duration(shutter,still));
        }
        if(locked&&sensorISO==0)b.set(CaptureRequest.CONTROL_AE_LOCK,true);
        if(torch)b.set(CaptureRequest.FLASH_MODE,CaptureRequest.FLASH_MODE_TORCH);
        if(still){
            b.set(CaptureRequest.JPEG_ORIENTATION,rotation.rear(caps.get(CameraCharacteristics.SENSOR_ORIENTATION)));
            b.set(CaptureRequest.JPEG_QUALITY,(byte)100);
        }
        return b.build();
    }
    private void repeat(){
        guide.cancel();
        if(session==null||taking)return;
        try{
            session.setRepeatingRequest(request(false),null,ui);
            highlightZoom();
            String wb=balance==WhiteBalance.DEFAULT?"":balance==WhiteBalance.LOCK?"WB locked  ":WhiteBalance.label(balance)+"  ";
            aeLock.setEnabled(sensorISO==0);exposure.setEnabled(sensorISO==0&&ev.supported());
            resetEv.setEnabled(exposure.isEnabled()&&compensation!=0);
            exposure.setContentDescription(String.format("Exposure compensation %+.2f EV",compensation*ev.step));
            if(sensorISO!=0){
                info.setText(wb+(manualFocus?"MF "+focus.getProgress()+"%  ":"")+"ISO "+sensorISO+"  "+ExposureSteps.label(shutter)
                    +String.format("  %.2f×",zoom)+(shutter>ExposureSteps.PREVIEW_LIMIT?"  Preview 1/15 s":""));
                return;
            }
            String offset=ev.supported()?String.format("   •   %+.2f EV",compensation*ev.step):"";
            info.setText(wb+(manualFocus?"MF "+focus.getProgress()+"%  ":"")+(macro?"MACRO 24   ":"")
                +String.format("%.2f×",zoom)+offset+(locked?"   LOCK":"")+(torch?"   LIGHT":""));
        }catch(Exception e){
            if(balance!=WhiteBalance.DEFAULT){
                balance=WhiteBalance.DEFAULT;repeat();
                Toast.makeText(this,"White balance reset to automatic",Toast.LENGTH_SHORT).show();
            }else if(sensorISO!=0){
                sensorISO=0;shutter=0;repeat();
                Toast.makeText(this,"Exposure rejected • automatic exposure restored",Toast.LENGTH_SHORT).show();
            }else if(manualFocus){
                focusMode(false);repeat();
                Toast.makeText(this,"Manual focus rejected • autofocus restored",Toast.LENGTH_SHORT).show();
            }else fail("Preview settings unavailable");
        }
    }
    private void shoot(){
        guide.cancel();
        if(session==null||taking)return;
        if(DeviceHeat.hot(this)){
            info.setText("Phone is hot • let it cool before shooting");return;
        }
        guide.silence();taking=true;info.setText("Capturing…");
        long token=awaiting.begin();
        deadline=()->retryCamera(token,"Photo timed out • please retry");
        ui.postDelayed(deadline,CaptureWait.timeoutMs(sensorISO==0?0:shutter));
        try{session.capture(request(true),new CameraCaptureSession.CaptureCallback(){
            public void onCaptureFailed(CameraCaptureSession s,CaptureRequest r,CaptureFailure f){
                retryCamera(token,"Capture failed • please retry");
            }
            public void onCaptureSequenceAborted(CameraCaptureSession s,int id){
                retryCamera(token,"Capture cancelled • please retry");
            }
        },ui);}catch(Exception e){retryCamera(token,"Capture failed • please retry");}
    }
    private void retryCamera(long token,String message){
        if(!awaiting.owns(token))return;
        close();
        if(saving)return;
        interrupted=false;
        Toast.makeText(this,message,Toast.LENGTH_LONG).show();
        open();
    }
    private void receive(ImageReader reader){
        if(!awaiting.waiting())return;
        final byte[] bytes;
        try(Image image=reader.acquireNextImage()){
            if(image==null)return;
            ByteBuffer buf=image.getPlanes()[0].getBuffer();
            if(!buf.hasRemaining())return;
            bytes=new byte[buf.remaining()];buf.get(bytes);
        }catch(RuntimeException|OutOfMemoryError error){
            android.util.Log.w("OmniLens","JPEG unavailable",error);
            return;
        }
        if(!awaiting.finish())return;
        clearDeadline();
        save(bytes,null);
    }
    private File captureFolder(){return new File(getNoBackupFilesDir(),"captures");}
    private void chooseRecovery(){
        info.setText("Checking pending photos…");
        io.execute(()->{
            try{
                File[] files=CaptureQueue.pending(captureFolder());
                String[] labels=new String[files.length];
                java.text.DateFormat date=java.text.DateFormat.getDateTimeInstance(
                    java.text.DateFormat.SHORT,java.text.DateFormat.MEDIUM);
                for(int i=0;i<files.length;i++){
                    File file=files[i];
                    labels[i]=(i+1)+". "+date.format(new Date(file.lastModified()))+" • "+
                        android.text.format.Formatter.formatFileSize(this,file.length());
                }
                ui.post(()->{
                    if(!active||taking||isFinishing()||isDestroyed())return;
                    if(files.length==0){info.setText("No pending photos");return;}
                    info.setText("Pending photos • "+files.length);
                    new android.app.AlertDialog.Builder(this).setTitle("Recover a JPEG")
                        .setItems(labels,(d,index)->{
                            if(active&&!taking)save(null,files[index].getName());
                        }).setNegativeButton("Cancel",null).show();
                });
            }catch(IOException error){
                ui.post(()->info.setText("Could not list pending photos"));
            }
        });
    }
    private void save(byte[] bytes,String name){
        double[] selected=bytes==null?null:look;
        taking=saving=true;
        info.setText(bytes==null?"Checking pending photos…":"Saving original…");
        io.execute(()->{
            try{
                String location=name==null?CaptureQueue.save(captureFolder(),bytes,this::publish):
                    CaptureQueue.recover(captureFolder(),name,this::publish);
                ui.post(()->{
                    if(location==null){saving=taking=false;open();info.setText("Selected photo no longer pending");return;}
                    setResult(RESULT_OK,new Intent().putExtra("original",location).putExtra("look",selected));finish();
                });
            }catch(Exception ex){
                ui.post(()->{saving=taking=false;open();info.setText("Save failed • check storage and Pro → Recover");});
            }
        });
    }
    private String publish(File source)throws IOException{
        if(Build.VERSION.SDK_INT<29){
            File dir=getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            if(dir==null)throw new IOException("Pictures unavailable");
            return Uri.fromFile(CaptureQueue.legacyCopy(source,dir)).toString();
        }
        ContentResolver resolver=getContentResolver();
        ContentValues cv=new ContentValues();
        cv.put(MediaStore.Images.Media.DISPLAY_NAME,source.getName());
        cv.put("mime_type","image/jpeg");cv.put("relative_path","Pictures/OmniLens");cv.put("is_pending",1);
        Uri collection=MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
        Uri uri=null;
        // Include unfinished rows owned by this app. Keep retries on the same ID.
        try(android.database.Cursor rows=resolver.query(MediaStore.setIncludePending(collection),
                new String[]{"_id","is_pending","relative_path"},
                "_display_name=? AND owner_package_name=?",
                new String[]{source.getName(),getPackageName()},null)){
            if(rows==null)throw new IOException("Cannot check previous save");
            while(rows.moveToNext()){
                String path=rows.getString(2);
                if(!"Pictures/OmniLens/".equals(path)&&!"Pictures/OmniLens".equals(path))continue;
                Uri existing=ContentUris.withAppendedId(collection,rows.getLong(0));
                if(rows.getInt(1)==0){
                    if(CaptureQueue.identical(source,resolver.openInputStream(existing)))return existing.toString();
                    throw new IOException("Existing photo differs from staged capture");
                }
                uri=existing;
            }
        }
        if(uri==null)uri=resolver.insert(collection,cv);
        if(uri==null)throw new IOException("MediaStore unavailable");
        final Uri pending=uri;
        CaptureQueue.copyVerified(source,resolver.openOutputStream(pending,"wt"),
            ()->resolver.openInputStream(pending));
        cv.clear();cv.put("is_pending",0);
        if(resolver.update(pending,cv,null,null)!=1)throw new IOException("Publish failed");
        return pending.toString();
    }
}
