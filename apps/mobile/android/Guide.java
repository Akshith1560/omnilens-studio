package studio.omnilens.engine;

import android.app.Activity;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.graphics.*;
import android.hardware.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;

final class Guide implements SensorEventListener {
    private final SensorManager sensors;
    private final TextView hud;
    private final ReferenceView overlay;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final SurfaceView view;
    private boolean active,waiting;
    private final FramingCoach coach=new FramingCoach();
    private TextToSpeech speech;
    private boolean voiceReady;
    private String lastInstruction="";
    private final Runnable voiceTimeout=()->{
        if(speech!=null&&!voiceReady)voiceUnavailable();
    };
    private void voiceUnavailable(){
        silence();
        Toast.makeText(view.getContext(),"Offline English voice unavailable • use on-screen guidance",Toast.LENGTH_SHORT).show();
    }
    private void stopInstruction(){
        if(!voiceReady||speech==null)return;
        try{
            if(speech.stop()!=TextToSpeech.SUCCESS)voiceUnavailable();
        }catch(RuntimeException unavailable){voiceUnavailable();}
    }
    private void instruct(String instruction,long now){
        if(!voiceReady||speech==null)return;
        if(!instruction.equals(lastInstruction)){
            stopInstruction();
            if(!voiceReady)return;
            lastInstruction=instruction;
        }
        if(!coach.shouldSpeak(instruction,now))return;
        try{
            if(speech.speak(instruction,TextToSpeech.QUEUE_FLUSH,null,"framing")!=TextToSpeech.SUCCESS)
                voiceUnavailable();
        }catch(RuntimeException unavailable){voiceUnavailable();}
    }
    private int voiceGeneration;
    boolean speakingEnabled(){return speech!=null;}
    void silence(){
        main.removeCallbacks(voiceTimeout);
        voiceGeneration++;
        voiceReady=false;
        lastInstruction="";
        coach.reset();
        TextToSpeech old=speech;
        speech=null;
        if(old!=null){
            try{old.stop();}catch(RuntimeException ignored){}
            try{old.shutdown();}catch(RuntimeException ignored){}
        }
    }
    private void voiceInitialized(int token,int status){
        if(token!=voiceGeneration||speech==null||voiceReady)return;
        if(status==TextToSpeech.SUCCESS){
            try{
                java.util.Set<Voice> voices=speech.getVoices();
                if(voices!=null)for(Voice voice:voices){
                    if(voice==null)continue;
                    java.util.Set<String> features=voice.getFeatures();
                    boolean missing=features!=null&&features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED);
                    if(FramingCoach.offlineEnglish(voice.getLocale(),voice.isNetworkConnectionRequired(),missing)
                            &&speech.setVoice(voice)==TextToSpeech.SUCCESS){
                        main.removeCallbacks(voiceTimeout);
                        voiceReady=true;
                        return;
                    }
                }
            }catch(RuntimeException unavailable){/* Keep visual coaching active. */}
        }
        voiceUnavailable();
    }
    void toggleVoice(){
        if(speech!=null){silence();return;}
        if(target==null){Toast.makeText(view.getContext(),"Choose a reference first",Toast.LENGTH_SHORT).show();return;}
        int token=++voiceGeneration;
        try{
            speech=new TextToSpeech(view.getContext().getApplicationContext(),
                status->main.post(()->voiceInitialized(token,status)));
            main.postDelayed(voiceTimeout,10000);
        }catch(RuntimeException unavailable){voiceUnavailable();}
    }
    private final AutoShutter trigger=new AutoShutter();
    private android.media.MediaActionSound chime;
    private void prepareChime(){
        if(chime!=null)return;
        try{
            chime=new android.media.MediaActionSound();
            chime.load(android.media.MediaActionSound.FOCUS_COMPLETE);
        }catch(RuntimeException error){releaseChime();}
    }
    private void releaseChime(){
        if(chime!=null){chime.release();chime=null;}
    }
    private TextView hold;
    private final Runnable expireHold=this::resetHold;
    private void resetHold(){
        trigger.reset();
        showHold();
    }
    private void showHold(){
        main.removeCallbacks(expireHold);
        hold.setVisibility(trigger.armed()?View.VISIBLE:View.GONE);
        hold.setText(trigger.holdLabel());
    }
    private Button toggle;
    private Runnable capture;
    void bind(Button button,Runnable action){
        toggle=button;capture=action;
        toggle.setOnClickListener(v->{
            if(target==null){
                Toast.makeText(v.getContext(),"Pro → Choose reference first",Toast.LENGTH_SHORT).show();
                return;
            }
            trigger.arm(!trigger.armed());
            showHold();
            if(trigger.armed()){
                prepareChime();
                Toast.makeText(v.getContext(),pinned()?"Hold angle and 95% match for 0.6 s":"Hold 95% match for 0.6 s",Toast.LENGTH_SHORT).show();
            }
            toggle.setText(trigger.armed()?"Cancel auto":"Auto shot");
        });
    }
    void cancel(){
        trigger.arm(false);
        showHold();
        if(toggle!=null)toggle.setText("Auto shot");
    }
    private void clearLiveAnalysis(){
        resetHold();
        coach.reset();
        meter.clear();
        score="";
        hud.setText("");
        stopInstruction();
    }
    void invalidateFraming(){
        cancel();
        clearLiveAnalysis();
    }
    private long last;
    private String score="";
    private int[] target;
    private final Bitmap sample=Bitmap.createBitmap(96,128,Bitmap.Config.ARGB_8888);
    boolean meterEnabled;
    int peaking;
    void setPeaking(int index){peaking=index;meter.clear();}
    private final MeterView meter;
    void toggleMeter(){
        meterEnabled=!meterEnabled;
        meter.clear();
        if(meterEnabled)Toast.makeText(view.getContext(),"Preview estimates • orange stripes for highlights, cyan dots for shadows",Toast.LENGTH_LONG).show();
    }
    private final AngleView aim;
    private final float[] matrix=new float[9],angles=new float[3],camera=new float[9];
    boolean pinned(){return aim.target.pinned();}
    void toggleTarget(){
        if(pinned()){
            aim.target.clear();aim.setVisibility(View.GONE);hud.setText(score);
            return;
        }
        if(!AutoShutter.fresh(SystemClock.elapsedRealtime(),last)){
            Toast.makeText(view.getContext(),"No recent rotation reading",Toast.LENGTH_SHORT).show();
            return;
        }
        aim.target.pin(matrix);aim.setVisibility(View.VISIBLE);aim.invalidate();
        Toast.makeText(view.getContext(),"Center the dot and point its tick up to match this angle",Toast.LENGTH_LONG).show();
    }
    Guide(Activity activity,FrameLayout stage,SurfaceView view){
        this.view=view;
        sensors=activity.getSystemService(SensorManager.class);
        overlay=new ReferenceView(activity,this::frameChanged);stage.addView(overlay);
        meter=new MeterView(activity);stage.addView(meter);
        aim=new AngleView(activity);stage.addView(aim);
        hold=new TextView(activity);
        hold.setTextColor(Color.WHITE);
        hold.setBackgroundColor(0xdd101216);
        hold.setPadding(18,12,18,12);
        hold.setVisibility(View.GONE);
        stage.addView(hold,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        hud=new TextView(activity);hud.setTextColor(Color.WHITE);hud.setBackgroundColor(0xbb101216);
        hud.setPadding(18,12,18,12);hud.setTextSize(13);
        stage.addView(hud,new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));
    }
    FrameWindow window=new FrameWindow(0,3,4);
    private int frameWidth=3,frameHeight=4;
    void selectRatio(int preset){
        meter.clear();
        window=new FrameWindow(preset,frameWidth,frameHeight);
        frameChanged();
    }
    void fit(int w,int h){
        if(w<1||h<1)return;
        aim.setLayoutParams(new FrameLayout.LayoutParams(w,h,Gravity.CENTER));
        meter.setLayoutParams(new FrameLayout.LayoutParams(w,h,Gravity.CENTER));
        overlay.setLayoutParams(new FrameLayout.LayoutParams(w,h,Gravity.CENTER));
        if(w!=frameWidth||h!=frameHeight){
            frameWidth=w;frameHeight=h;
            selectRatio(window.preset);
        }
    }
    void start(){
        nextHeatCheck=0;active=true;
        Sensor s=sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if(s!=null)sensors.registerListener(this,s,SensorManager.SENSOR_DELAY_UI);
        main.removeCallbacks(check);main.post(check);
    }
    void stop(){releaseChime();last=0;aim.setVisibility(View.GONE);hud.setText("");meter.clear();silence();cancel();active=false;sensors.unregisterListener(this);main.removeCallbacks(check);}
    public void onAccuracyChanged(Sensor sensor,int accuracy){}
    public void onSensorChanged(SensorEvent e){
        long now=SystemClock.elapsedRealtime(),sampleTime=e.timestamp/1000000L;
        if(!active||!AutoShutter.fresh(now,sampleTime)||sampleTime-last<100)return;
        if(pinned()&&!AutoShutter.fresh(sampleTime,last))resetHold();
        last=sampleTime;

        SensorManager.getRotationMatrixFromVector(matrix,e.values);
        if(pinned()){
            aim.target.update(matrix);
            if(!aim.target.aligned()){trigger.angleBlocked(false);showHold();}
            aim.setVisibility(View.VISIBLE);aim.invalidate();
            String cue=aim.target.error<=10?String.format(Locale.US,"  Roll %+.1f°",aim.target.roll):"";
            hud.setText((aim.target.aligned()?"Angle matched":String.format(Locale.US,"Target %.1f°",aim.target.error)+cue)+score);
            return;
        }
        SensorManager.remapCoordinateSystem(matrix,SensorManager.AXIS_X,SensorManager.AXIS_Z,camera);
        SensorManager.getOrientation(camera,angles);
        hud.setText(String.format(Locale.US,"Yaw %.0f°   Pitch %.0f°   Roll %.0f°%s",Math.toDegrees(angles[0]),Math.toDegrees(angles[1]),Math.toDegrees(angles[2]),score));
    }
    private Bitmap photo;
    private NativeJob job;
    private final ReferenceMask<Bitmap> personMask=new ReferenceMask<>();
    private int styleVersion,ink,activeStyle;
    void chooseInk(Activity owner,java.util.concurrent.Executor imports){
        new android.app.AlertDialog.Builder(owner).setTitle("Outline and silhouette color")
            .setSingleChoiceItems(SmartOutline.labels,ink,(dialog,index)->{
                dialog.dismiss();
                if(index==ink)return;
                ink=index;
                if(activeStyle==1||activeStyle==4)style(owner,activeStyle,imports);
                else Toast.makeText(owner,"Color set for Outline and AI silhouette",Toast.LENGTH_SHORT).show();
            }).setNegativeButton("Cancel",null).show();
    }
    void closeJob(){styleVersion++;if(job!=null){personMask.cancel();job.close();job=null;}}
    void opacity(int value){overlay.opacity(value);}
    int opacity(){return overlay.opacity();}
    void compare(Activity owner,java.util.concurrent.Executor imports){
        new android.app.AlertDialog.Builder(owner).setTitle("Show reference on")
            .setSingleChoiceItems(new String[]{"Left","Right","Top","Bottom"},overlay.side.ordinal(),(dialog,index)->{
                dialog.dismiss();
                overlay.side=OverlayGeometry.Side.values()[index];
                style(owner,3,imports);
            }).setNegativeButton("Cancel",null).show();
    }
    boolean split(){return overlay.split();}
    boolean mirrored(){return overlay.mirrored();}
    boolean locked(){return overlay.locked;}
    void toggleLock(){overlay.locked=!overlay.locked;}
    void resetFrame(){overlay.frame.reset();overlay.invalidate();frameChanged();}
    private void frameChanged(){
        stopInstruction();
        coach.reset();cancel();score="";hud.setText("");
        if(!overlay.adjusting&&photo!=null)scoreReference(photo);
    }
    void mirror(){
        if(target==null)return;
        stopInstruction();
        coach.reset();cancel();score="";hud.setText("");
        overlay.frame.flip();overlay.mirror(!mirrored());
        target=OverlayGeometry.mirror(target,96);
    }
    boolean loaded(){return photo!=null;}
    void style(Activity owner,int index,java.util.concurrent.Executor imports){
        if(photo==null)return;
        activeStyle=index;
        if(personMask.retarget(index,ink))return;
        closeJob();
        int preset=ink;
        overlay.split(index==3);
        overlay.setImageBitmap(photo);
        if(index==3){
            Toast.makeText(owner,overlay.side.horizontal?"Drag up or down to compare":"Drag left or right to compare",Toast.LENGTH_SHORT).show();
            return;
        }
        if(index==0)return;
        if(index==1){
            int version=styleVersion;
            Bitmap reference=photo;
            imports.execute(()->{
                Bitmap outline=null;
                try{
                    int w=reference.getWidth(),h=reference.getHeight();
                    int[] pixels=new int[w*h];
                    reference.getPixels(pixels,0,w,0,0,w,h);
                    if(SmartOutline.draw(pixels,w,h)>0){
                        SmartOutline.paint(pixels,w,preset);
                        outline=Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
                    }
                }catch(RuntimeException|OutOfMemoryError error){
                    android.util.Log.w("OmniLens","Outline unavailable",error);
                }
                Bitmap result=outline;
                main.post(()->{
                    if(version!=styleVersion||owner.isDestroyed()||owner.isFinishing())return;
                    if(result!=null)overlay.setImageBitmap(result);
                    else Toast.makeText(owner,"No clear outline • showing photo",Toast.LENGTH_SHORT).show();
                });
            });
            return;
        }
        Bitmap cached=personMask.get();
        if(cached!=null){
            renderPerson(owner,imports,cached,index,preset);
            return;
        }
        long selection=personMask.start();
        Toast.makeText(owner,"Finding the person on device…",Toast.LENGTH_SHORT).show();
        job=new NativeJob(owner,photo,data->{
            job=null;
            Bitmap mask=data.getParcelable("mask");
            if(personMask.accept(selection,mask)){
                renderPerson(owner,imports,mask,personMask.style(),personMask.ink());
            }else if(mask==null){
                Toast.makeText(owner,NativeFailure.describe(false,data.getString("failure")),Toast.LENGTH_LONG).show();
            }
        });
        job.start();
    }
    private void renderPerson(Activity owner,java.util.concurrent.Executor imports,Bitmap mask,int index,int preset){
        int version=styleVersion;
        Bitmap reference=photo;
        imports.execute(()->{
            Bitmap guide=null;
            try{
                if(index==4){
                    int w=reference.getWidth(),h=reference.getHeight();
                    Bitmap scaled=Bitmap.createScaledBitmap(mask,w,h,true);
                    int[] pixels=new int[w*h];
                    scaled.getPixels(pixels,0,w,0,0,w,h);
                    if(SmartOutline.silhouette(pixels,w,h)>0){
                        SmartOutline.paint(pixels,w,preset);
                        guide=Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
                    }
                }else guide=Portrait.apply(reference,mask,1);
            }catch(RuntimeException|OutOfMemoryError error){
                android.util.Log.w("OmniLens","Person guide unavailable",error);
            }
            Bitmap result=guide;
            main.post(()->{
                if(version!=styleVersion||owner.isDestroyed()||owner.isFinishing())return;
                if(result!=null)overlay.setImageBitmap(result);
                else Toast.makeText(owner,"Person guide unavailable • showing photo",Toast.LENGTH_SHORT).show();
            });
        });
    }
    void set(Bitmap reference){
        closeJob();personMask.reset();activeStyle=0;overlay.frame.reset();overlay.locked=false;overlay.adjusting=false;photo=reference;overlay.split(false);overlay.mirror(false);
        silence();cancel();score="";hud.setText("");target=null;overlay.setImageBitmap(reference);
        if(reference==null)return;
        scoreReference(reference);
    }
    private void scoreReference(Bitmap reference){
        Bitmap crop=Bitmap.createBitmap(96,128,Bitmap.Config.ARGB_8888);
        float scale=Math.max(96f/reference.getWidth(),128f/reference.getHeight());
        Matrix m=new Matrix();m.setScale(scale,scale);m.postTranslate((96-reference.getWidth()*scale)/2,(128-reference.getHeight()*scale)/2);
        Canvas canvas=new Canvas(crop);overlay.transform(canvas,96,128);canvas.drawBitmap(reference,m,new Paint(Paint.FILTER_BITMAP_FLAG));
        target=edges(crop,new int[96*128]);window.mask(target,96);
    }
    private final int[] pixels=new int[96*128],liveEdges=new int[96*128];
    private int thermal=-1;
    private long nextHeatCheck;
    private int[] edges(Bitmap image,int[] outline){
        image.getPixels(pixels,0,96,0,0,96,128);
        for(int i=0;i<pixels.length;i++){int c=pixels[i];pixels[i]=(Color.red(c)+2*Color.green(c)+Color.blue(c))/4;}
        java.util.Arrays.fill(outline,0);
        for(int y=1;y<127;y++)for(int x=1;x<95;x++){
            int i=y*96+x;outline[i]=(Math.abs(pixels[i+1]-pixels[i-1])+Math.abs(pixels[i+96]-pixels[i-96])>55)?1:0;
        }
        return outline;
    }
    private final Runnable check=new Runnable(){
        public void run(){
            if(!active)return;
            long now=SystemClock.elapsedRealtime();
            if(now>=nextHeatCheck){
                nextHeatCheck=now+1000;
                boolean previouslyHot=AnalysisPace.pause(thermal);
                thermal=DeviceHeat.status(view.getContext());
                boolean hot=AnalysisPace.pause(thermal);
                if(hot!=previouslyHot){
                    cancel();coach.reset();meter.clear();
                    stopInstruction();
                    if(toggle!=null)toggle.setEnabled(!hot);
                }
                if(hot||previouslyHot){
                    score=hot?"\nPhone hot • analysis paused":"";
                    hud.setText(score);
                }
            }
            if(AnalysisPace.pause(thermal)){
                main.postDelayed(this,1000);return;
            }
            if(pinned()&&!AutoShutter.fresh(now,last)){
                trigger.angleBlocked(true);showHold();
                aim.setVisibility(View.GONE);
                hud.setText("Waiting for angle sensor"+score);
            }
            if(view.hasWindowFocus()&&(meterEnabled||peaking!=0||target!=null)&&!overlay.adjusting&&!waiting&&view.getHolder().getSurface().isValid()){
                final long token=trigger.frameToken();
                final long requested=SystemClock.elapsedRealtime();
                waiting=true;
                try{PixelCopy.request(view,sample,result->{
                    waiting=false;
                    if(!trigger.current(token)||!active)return;
                    if(!view.hasWindowFocus()){invalidateFraming();return;}
                    if(result!=PixelCopy.SUCCESS
                        ||!trigger.acceptFrame(requested,SystemClock.elapsedRealtime())){
                        clearLiveAnalysis();
                        return;
                    }
                    if(meterEnabled||peaking!=0)meter.update(sample,window,meterEnabled,FocusAssist.COLORS[peaking]);
                    if(target==null)return;
                    int[] current=edges(sample,liveEdges);window.mask(current,96);int either=0,both=0;
                    for(int i=0;i<current.length;i++){either+=target[i]|current[i];both+=target[i]&current[i];}
                    String cue=FramingCoach.cue(target,current,96);
                    long nowFrame=SystemClock.elapsedRealtime();
                    boolean pinnedFrame=pinned(),aligned=aim.target.aligned();
                    String instruction=AutoShutter.guidance(cue,pinnedFrame,aligned,nowFrame,last);
                    // The angle HUD supplies direction while pinned. Keep its score independent of the voice cue.
                    score=cue.isEmpty()?"\n"+instruction:"\n"+(pinnedFrame?"Framing":cue)+"  ·  "+AutoShutter.percent(both,either)+"%";
                    if(sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)==null)hud.setText(score);
                    boolean fire=trigger.updateFrame(nowFrame,both,either,pinnedFrame,aligned,last,cue);
                    if(!fire)instruct(instruction,nowFrame);
                    if(fire){
                        cancel();
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        if(chime!=null){
                            try{chime.play(android.media.MediaActionSound.FOCUS_COMPLETE);}
                            catch(RuntimeException error){releaseChime();}
                        }
                        capture.run();
                    }else if(trigger.armed()){
                        showHold();
                        main.postDelayed(expireHold,AutoShutter.MAX_GAP_MS+1);
                    }
                },main);}catch(IllegalArgumentException e){waiting=false;clearLiveAnalysis();}
            }
            main.postDelayed(this,AnalysisPace.delay(thermal,target!=null));
        }
    };
}
