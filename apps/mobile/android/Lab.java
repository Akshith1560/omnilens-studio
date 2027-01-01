package studio.omnilens.engine;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.nio.ByteBuffer;
import java.util.concurrent.*;

public final class Lab extends Activity {
    static native double process(ByteBuffer rgba,int w,int h,float ev,float sat,float grade,float detail);
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final SeekBar[] sliders=new SeekBar[4];
    private final String[] names={"Exposure","Saturation","Cross film","Detail"};
    private final int[] defaults={50,50,0,0};
    private Bitmap source,result,mask;
    private int portrait;
    private final EditHistory history=new EditHistory();
    private Button undo,redo;
    private int historyMove;
    private EditHistory.State recipe(){
        int[] values=new int[sliders.length];
        for(int i=0;i<values.length;i++)values[i]=sliders[i].getProgress();
        return new EditHistory.State(values,filter,strength,match,portrait,reference);
    }
    private void restore(EditHistory.State state){
        for(int i=0;i<sliders.length;i++)sliders[i].setProgress(state.sliders[i]);
        filter=state.filter;strength=state.strength;match=state.match;
        portrait=state.portrait;reference=state.reference;
    }
    private void historyButtons(){
        undo.setEnabled(!busy&&history.canUndo());redo.setEnabled(!busy&&history.canRedo());
        undo.setAlpha(undo.isEnabled()?1f:.42f);redo.setAlpha(redo.isEnabled()?1f:.42f);
    }
    private void travel(boolean forward){
        historyMove=forward?1:-1;
        restore(history.step(forward));render();
    }
    private void rollback(String message){
        if(historyMove!=0)history.step(historyMove<0);
        historyMove=0;restore(history.current());showEdit();preview.setImageBitmap(result);
        lock(false,message);
    }
    private Button compare;
    private void showEdit(){
        preview.setTag(null);compare.setText("Show original");
        preview.setContentDescription("Edited preview. Drag to compare with original.");
    }
    private ImageView preview;
    private LinearLayout root;
    private TextView status;
    private boolean busy;
    private final int orange=0xffff672e;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView label(String s,int size,int color){
        TextView t=new TextView(this);
        t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    private LinearLayout row(){
        LinearLayout l=new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(l,-1,dp(48)); return l;
    }
    private Button button(LinearLayout parent,String s,boolean hot,View.OnClickListener click){
        Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(14);
        b.setPadding(0,0,0,0);b.setTextColor(hot?Color.BLACK:Color.WHITE);
        GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(14));bg.setColor(hot?orange:0xff202329);
        b.setBackground(bg);b.setOnClickListener(v->{if(!busy)click.onClick(v);});
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(44),1);p.setMargins(dp(3),0,dp(3),0);
        parent.addView(b,p);return b;
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null)retry=ExportQueue.restore(exportDir(),state.getString("exportRetry"));
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xff0e1014);
        root.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(dp(14),i.getSystemWindowInsetTop()+dp(6),dp(14),i.getSystemWindowInsetBottom()+dp(8));return i;
        });
        setContentView(root);
        LinearLayout header=row();
        undo=button(header,"Undo",false,v->travel(false));
        redo=button(header,"Redo",false,v->travel(true));
        button(header,"Match colors",false,v->matchMenu());
        preview=new ImageView(this){
            final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
            final RectF photo=new RectF();
            float touch;
            boolean dragging;
            CharSequence previous;
            @Override public boolean onTouchEvent(MotionEvent e){
                int action=e.getActionMasked();
                if(action==MotionEvent.ACTION_DOWN){
                    if(busy||source==result||getTag()!=null)return false;
                    previous=status.getText();
                    dragging=true;
                    status.setText("Left • Original     Right • Edited");
                }
                if(!dragging)return false;
                touch=e.getX();
                if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                    dragging=false;
                    if(!busy&&"Left • Original     Right • Edited".contentEquals(status.getText()))
                        status.setText(previous);
                }
                invalidate();
                return true;
            }
            @Override protected void onDraw(Canvas canvas){
                super.onDraw(canvas);
                if(!dragging||busy||getTag()!=null||getDrawable()==null)return;
                photo.set(getDrawable().getBounds());
                getImageMatrix().mapRect(photo);
                float x=PreviewPixels.divider(touch,photo.left,photo.right);
                int saved=canvas.save();
                canvas.clipRect(photo.left,photo.top,x,photo.bottom);
                canvas.drawColor(Color.BLACK);
                canvas.drawBitmap(source,null,photo,paint);
                canvas.restoreToCount(saved);
                paint.setColor(Color.WHITE);
                paint.setStrokeWidth(dp(2));
                canvas.drawLine(x,photo.top,x,photo.bottom,paint);
            }
        };preview.setBackgroundColor(Color.BLACK);
        preview.setContentDescription("Edited preview. Drag to compare with original.");
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(preview,new LinearLayout.LayoutParams(-1,0,1));
        status=label("Select a photo or adjust the test chart",13,0xffc5ced9);root.addView(status,-1,dp(38));
        for(int i=0;i<4;i++){
            final int k=i;
            LinearLayout r=row();r.addView(label(names[i],14,Color.WHITE),dp(84),-1);
            SeekBar bar=sliders[i]=new SeekBar(this);bar.setMax(100);bar.setContentDescription(names[i]);
            bar.setProgressTintList(android.content.res.ColorStateList.valueOf(orange));
            bar.setThumbTintList(android.content.res.ColorStateList.valueOf(orange));
            r.addView(bar,new LinearLayout.LayoutParams(0,-1,1));
            TextView val=label("",13,0xffd5dae2);r.addView(val,dp(48),-1);
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar s){}
                public void onStopTrackingTouch(SeekBar s){render();}
                public void onProgressChanged(SeekBar s,int x,boolean user){
                    val.setText(k==0?String.format("%+.1f",(x-50)/16.67):(k==1?2*x:x)+"%");
                }
            });
            bar.setProgress(defaults[i]);if(defaults[i]==0)val.setText("0%");
        }
        LinearLayout controls=row();
        compare=button(controls,"Show original",false,v->{
            if(source==result){
                status.setText("No visible edits • try Filters or adjust a slider");
                return;
            }
            boolean original=preview.getTag()==null;
            preview.setImageBitmap(original?source:result);preview.setTag(original?Boolean.TRUE:null);
            compare.setText(original?"Show edits":"Show original");
            preview.setContentDescription(original?"Original preview. Tap Show edits to return.":"Edited preview. Drag to compare with original.");
            status.setText(original?"Original preview • Export saves edits":"Edited preview • original file unchanged");
        });
        button(controls,"Reset",false,v->{
            match=0;filter=0;portrait=0;showEdit();for(int i=0;i<4;i++)sliders[i].setProgress(defaults[i]);render();
        });
        button(controls,"Diagnostics",false,v->diagnostics());
        LinearLayout effects=row();
        button(effects,"Filters",false,v->filters());
        button(effects,"AI portrait",false,v->new android.app.AlertDialog.Builder(this).setTitle("On-device portrait").setItems(new String[]{"Off","Cut out person","Blur background","Color pop"},(dialog,index)->{portrait=index;showEdit();render();}).show());
        button(effects,"Camera",true,v->startActivityForResult(new Intent(this,Capture.class),3));
        LinearLayout actions=row();
        button(actions,"Open photo",false,v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),1));
        button(actions,"Export",true,v->exportMenu());
        source=Bitmap.createBitmap(900,600,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(source);Paint paint=new Paint();
        paint.setShader(new LinearGradient(0,0,900,0,new int[]{0xff25284b,0xff386ec9,0xff21b697,0xffe5c66d,0xffed6237,0xff7e2942},null,Shader.TileMode.CLAMP));
        c.drawPaint(paint);paint.setShader(null);
        for(int i=0;i<12;i++){int x=i*255/11;paint.setColor(Color.rgb(x,x,x));c.drawRect(i*75,490,(i+1)*75,600,paint);}
        paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);
        for(int i=0;i<8;i++)c.drawCircle(450,245,40+i*22,paint);
        result=source;preview.setImageBitmap(source);history.start(recipe());historyButtons();
    }
    private void lock(boolean value,String msg){
        busy=value;status.setText(msg);historyButtons();
        for(SeekBar bar:sliders)bar.setEnabled(!value);
    }
    private NativeJob pending;
    private static String checkCodecs(){
        try{
            int w=CodecProbe.WIDTH,h=CodecProbe.HEIGHT;
            Bitmap chart=Bitmap.createBitmap(CodecProbe.pattern(),w,h,Bitmap.Config.ARGB_8888);
            int[] original=new int[w*h],actual=new int[w*h];
            chart.getPixels(original,0,w,0,0,w,h);
            for(int index:new int[]{0,3}){
                java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
                if(!encode(chart,index,bytes))return formats[index]+" encoding failed";
                byte[] data=bytes.toByteArray();
                Bitmap decoded=BitmapFactory.decodeByteArray(data,0,data.length);
                if(decoded==null)return formats[index]+" decoding failed";
                if(decoded.getWidth()!=w||decoded.getHeight()!=h)return formats[index]+" dimensions changed";
                decoded.getPixels(actual,0,w,0,0,w,h);
                int changes=CodecProbe.differences(original,actual,w,h);
                if(changes!=0)return formats[index]+" • "+changes+" pixels changed";
            }
            return "PNG and lossless WebP passed • 33,024 pixels each";
        }catch(RuntimeException|OutOfMemoryError error){return "Codec check unavailable";}
    }
    private void diagnostics(){
        android.content.SharedPreferences prefs=getPreferences(MODE_PRIVATE);
        String last=NativeFailure.attemptSummary(prefs.getLong("benchmarkStarted",0),prefs.getString("lastBenchmark",null));
        android.app.AlertDialog.Builder menu=new android.app.AlertDialog.Builder(this).setTitle("Studio diagnostics");
        if(last!=null)menu.setNeutralButton("Last 4K attempt",(d,w)->
            new android.app.AlertDialog.Builder(this).setTitle("Last 4K attempt")
                .setMessage(last).setPositiveButton("Done",null).show());
        menu
            .setItems(android.os.Build.VERSION.SDK_INT>=30?
                new String[]{"Run 4K test","Recent app exits","Test lossless exports"}:
                new String[]{"Run 4K test","Recent app exits"},(dialog,index)->{
                if(index==2){
                    lock(true,"Testing PNG and lossless WebP…");
                    worker.execute(()->{
                        String message=checkCodecs();
                        runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())lock(false,message);});
                    });
                    return;
                }
                if(index==0){runNative(true);return;}
                lock(true,"Checking Android exit history…");
                worker.execute(()->{
                    String report=ExitReport.report(this,last);
                    runOnUiThread(()->{
                        if(isDestroyed()||isFinishing())return;
                        lock(false,"Review the report before sharing");
                        new android.app.AlertDialog.Builder(this).setTitle("Recent app exits")
                            .setMessage(report).setPositiveButton("Done",null)
                            .setNeutralButton("Share text",(d,w)->{
                                Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain")
                                    .putExtra(Intent.EXTRA_TEXT,report);
                                try{startActivity(Intent.createChooser(send,"Share diagnostics"));}
                                catch(RuntimeException unavailable){status.setText("Sharing unavailable on this device");}
                            }).show();
                    });
                });
            }).show();
    }
    private void runNative(boolean benchmark){
        if(DeviceHeat.hot(this)){
            if(benchmark)status.setText("Phone hot • retry 4K after cooling");
            else rollback("Phone hot • retry portrait after cooling");
            return;
        }
        lock(true,benchmark?"Testing 4K GPU performance…":"Looking for a person…");
        if(!benchmark){startNative(false);return;}
        // Persist before binding so a process exit cannot expose the previous timing as current.
        worker.execute(()->{
            boolean recorded=getPreferences(MODE_PRIVATE).edit().remove("lastBenchmark")
                .putLong("benchmarkStarted",System.currentTimeMillis()).commit();
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                if(!recorded){lock(false,"4K • Could not save test status • check storage");return;}
                startNative(true);
            });
        });
    }
    private void startNative(boolean benchmark){
        pending=new NativeJob(this,benchmark?null:source,data->{
            pending=null;
            if(benchmark){
                String report=NativeFailure.benchmarkResult(data.getDouble("ms",Double.NaN),data.getString("failure"));
                getPreferences(MODE_PRIVATE).edit().putString("lastBenchmark",report).apply();
                lock(false,report);
            }else{
                mask=data.getParcelable("mask");
                if(mask==null){rollback(NativeFailure.describe(false,data.getString("failure")));}
                else{busy=false;render();}
            }
        });
        pending.start();
    }
    private double[] reference;
    private int match;
    private void matchMenu(){
        if(reference!=null){matchAmount(reference);return;}
        pickReference();
    }
    private void pickReference(){
        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*")
            .addCategory(Intent.CATEGORY_OPENABLE),4);
    }
    private void matchAmount(double[] candidate){
        SeekBar bar=new SeekBar(this);
        bar.setContentDescription("Reference color strength");
        bar.setMax(100);bar.setProgress(candidate==reference&&match>0?match:60);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
            .setTitle("Match colors • "+bar.getProgress()+"%").setView(bar)
            .setMessage("Match the reference palette and contrast. Your original stays unchanged.")
            .setNeutralButton("Replace",(d,i)->pickReference())
            .setNegativeButton("Off",(d,i)->{match=0;render();})
            .setPositiveButton("Apply",(d,i)->{reference=candidate;match=bar.getProgress();render();}).show();
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int n,boolean user){dialog.setTitle("Match colors • "+n+"%");}
        });
    }
    private static final String[] formats=ExportQueue.labels;
    private java.io.File retry;
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        if(retry!=null)state.putString("exportRetry",retry.getName());
    }
    private java.io.File exportDir(){return new java.io.File(getNoBackupFilesDir(),"exports");}
    private void recoverExports(){
        lock(true,"Checking exports…");
        worker.execute(()->{
            try{
                java.io.File[] files=ExportQueue.pending(exportDir());
                long bytes=0;
                for(java.io.File file:files)bytes+=file.length();
                String total=android.text.format.Formatter.formatFileSize(this,bytes);
                String[] labels=new String[files.length];
                java.text.DateFormat date=java.text.DateFormat.getDateTimeInstance(
                    java.text.DateFormat.SHORT,java.text.DateFormat.MEDIUM);
                for(int i=0;i<files.length;i++)labels[i]=(i+1)+". "+formats[ExportQueue.format(files[i])]+" • "+
                    date.format(new java.util.Date(files[i].lastModified()))+" • "+
                    android.text.format.Formatter.formatFileSize(this,files[i].length());
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    lock(false,files.length==0?"No pending exports":"Select a recovery copy");
                    if(files.length==0)return;
                    new android.app.AlertDialog.Builder(this).setTitle("Pending exports • "+total)
                        .setItems(labels,(d,i)->previewPending(files[i],labels[i])).show();
                });
            }catch(java.io.IOException e){runOnUiThread(()->lock(false,"Could not list pending exports"));}
        });
    }
    private void previewPending(java.io.File file,String label){
        lock(true,"Loading recovery preview…");
        worker.execute(()->{
            Bitmap thumb=null;
            String size="";
            try{
                BitmapFactory.Options options=new BitmapFactory.Options();
                options.inJustDecodeBounds=true;
                BitmapFactory.decodeFile(file.getPath(),options);
                int sample=ExportQueue.previewSample(options.outWidth,options.outHeight);
                if(sample>0){
                    size=options.outWidth+" × "+options.outHeight;
                    options.inJustDecodeBounds=false;
                    options.inSampleSize=sample;
                    options.inScaled=false;
                    thumb=BitmapFactory.decodeFile(file.getPath(),options);
                }
            }catch(RuntimeException|OutOfMemoryError unavailable){
                // A missing thumbnail must not prevent byte-for-byte recovery.
            }
            Bitmap image=thumb;
            String dimensions=size;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                lock(false,"Pending export");
                android.app.AlertDialog.Builder choice=new android.app.AlertDialog.Builder(this)
                    .setTitle(label).setMessage((image==null?"Preview unavailable • ":"")+dimensions+
                        "\nAn exact match with a saved file removes only this recovery copy.");
                if(image!=null){
                    ImageView view=new ImageView(this);
                    view.setImageBitmap(image);
                    view.setAdjustViewBounds(true);
                    view.setMaxHeight(dp(170));
                    view.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    view.setContentDescription("Pending export preview");
                    choice.setView(view);
                }
                choice
                    .setPositiveButton("Save again",(dialog,which)->{
                        retry=file;pickOutput(ExportQueue.format(retry),20);
                    }).setNegativeButton("Check saved file",(dialog,which)->{
                        retry=file;
                        try{
                            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                                .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),30+ExportQueue.format(retry));
                        }catch(android.content.ActivityNotFoundException unavailable){
                            retry=null;status.setText("File picker unavailable");
                        }
                    })
                    .setNeutralButton("Discard",(dialog,which)->confirmDiscard(file,label)).show();
            });
        });
    }
    private void confirmDiscard(java.io.File file,String label){
        new android.app.AlertDialog.Builder(this).setTitle("Discard recovery copy?")
            .setMessage(label+"\nThis cannot be undone. Files saved outside Studio will stay in place.")
            .setNegativeButton("Keep",null)
            .setPositiveButton("Discard",(dialog,which)->{
                lock(true,"Removing copy…");
                worker.execute(()->{
                    boolean removed=ExportQueue.discard(file);
                    runOnUiThread(()->{
                        if(!isDestroyed()&&!isFinishing())lock(false,removed?"Recovery copy removed":"Copy unavailable");
                    });
                });
            }).show();
    }
    private void checkSaved(java.io.File file,android.net.Uri uri){
        String message;
        try{
            ExportCheck.Result check=ExportQueue.reconcile(file,()->getContentResolver().openInputStream(uri));
            message=check==ExportCheck.Result.VERIFIED?"Exact match • recovery copy removed":
                check==ExportCheck.Result.DIFFERENT?"Different file • recovery copy kept":
                "Could not read file • recovery copy kept";
        }catch(Exception error){message="Check interrupted • review Pending exports";}
        String result=message;
        runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())lock(false,result);});
    }
    private void deliver(java.io.File file,android.net.Uri uri,String description){
        String message;
        try{
            ExportCheck.Result check=ExportQueue.deliver(file,()->getContentResolver().openOutputStream(uri,"wt"),
                ()->getContentResolver().openInputStream(uri));
            message=check==ExportCheck.Result.VERIFIED?description+" • saved and verified":
                check==ExportCheck.Result.DIFFERENT?"File differs • Export → Pending exports":
                "Unverified • check Files or Export → Pending exports";
        }catch(Exception error){message="Save failed • retry elsewhere via Export → Pending exports";}
        String msg=message;
        runOnUiThread(()->{lock(false,msg);Toast.makeText(this,msg,Toast.LENGTH_LONG).show();});
    }
    private android.net.Uri originalUri;
    private int originalWidth,originalHeight;
    private void chooseOutput(int format,Bitmap image){
        lock(true,"Encoding "+formats[format]+"…");
        worker.execute(()->{
            ExitReport.mark(this,ExitTask.EXPORT);
            try{
                java.io.File staged=stageImage(format,image);
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    retry=staged;
                    lock(false,"Choose where to save "+formats[format]);
                    pickOutput(format,10);
                });
            }catch(OutOfMemoryError error){
                runOnUiThread(()->lock(false,"Low memory • try a smaller export"));
            }catch(Exception error){
                String free=android.text.format.Formatter.formatFileSize(this,getNoBackupFilesDir().getUsableSpace());
                runOnUiThread(()->lock(false,"Encoding failed • "+free+" available locally • try a smaller export"));
            }finally{ExitReport.mark(this,null);}
        });
    }
    private void pickOutput(int format,int base){
        String[] types={"image/png","image/jpeg","image/webp","image/webp"};
        String[] ends={"png","jpg","webp","webp"};
        try{
            startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(types[format])
                .putExtra(Intent.EXTRA_TITLE,"OmniLens."+ends[format]),base+format);
        }catch(android.content.ActivityNotFoundException unavailable){
            retry=null;
            status.setText("Picker unavailable • copy kept in Pending exports");
        }
    }
    private static PortraitStrip.Map mapOf(Bitmap bitmap){
        int w=bitmap.getWidth(),h=bitmap.getHeight();
        int[] pixels=new int[w*h];
        bitmap.getPixels(pixels,0,w,0,0,w,h);
        return new PortraitStrip.Map(pixels,w,h);
    }
    private void largeExport(int format){
        if(DeviceHeat.hot(this)){status.setText("Phone hot • let it cool before source-size export");return;}
        Bitmap person=mask;
        EditHistory.State edits=recipe();
        android.net.Uri input=originalUri;
        int w=originalWidth,h=originalHeight;
        lock(true,"Preparing "+w+" × "+h+" "+formats[format]+"…");
        worker.execute(()->{
            try{
                Runtime rt=Runtime.getRuntime();
                long available=rt.maxMemory()-rt.totalMemory()+rt.freeMemory();
                if(!StripRenderer.fitsExport(w,h,available,format>=2)){
                    runOnUiThread(()->lock(false,"Insufficient memory • use preview export"));
                    return;
                }
                Bitmap full=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),input),(d,info,s)->{
                    if(info.getSize().getWidth()!=w||info.getSize().getHeight()!=h)
                        throw new IllegalArgumentException("Source dimensions changed");
                    d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    d.setMutableRequired(true);
                    d.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
                });
                double[] from=edits.match>0?LookSample.extract(source):null;
                ReferenceLook look=from!=null&&edits.reference!=null?new ReferenceLook(from,edits.reference):null;
                StripRenderer.Rows rows=new StripRenderer.Rows(){
                    public void read(int[] a,int y,int count){full.getPixels(a,0,w,0,y,w,count);}
                    public void write(int[] a,int start,int y,int count){
                        if(format==1&&edits.portrait==0)StripRenderer.whiteMatte(a,start,w*count);
                        full.setPixels(a,start,w,0,y,w,count);
                    }
                };
                StripRenderer.render(rows,w,h,edits,look);
                if(edits.portrait!=0){
                    if(person==null)throw new IllegalStateException("Missing portrait mask");
                    PortraitStrip.Map blur=null;
                    if(edits.portrait==2){
                        blur=mapOf(Bitmap.createScaledBitmap(full,Math.max(1,source.getWidth()/32),
                            Math.max(1,source.getHeight()/32),true));
                    }
                    full.setHasAlpha(true);
                    PortraitStrip.apply(rows,w,h,edits.portrait,mapOf(person),blur,format==1);
                }
                if(format==1)full.setHasAlpha(false);
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    lock(false,"Choose where to save the source-size "+formats[format]);
                    chooseOutput(format,full);
                });
            }catch(Exception|OutOfMemoryError error){
                runOnUiThread(()->lock(false,"Source-size export unavailable • try preview export"));
            }
        });
    }
    private void exportMenu(){
        String size=result.getWidth()+" × "+result.getHeight();
        boolean larger=originalUri!=null&&(originalWidth>result.getWidth()||originalHeight>result.getHeight());
        boolean full=larger&&(portrait==0||mask!=null)&&StripRenderer.fits(originalWidth,originalHeight,Long.MAX_VALUE);
        int sdk=android.os.Build.VERSION.SDK_INT;
        int count=ExportQueue.count(sdk);
        String[] options=ExportQueue.options(sdk,size,full?originalWidth+" × "+originalHeight:null);
        String title=ExportQueue.caption(source!=result,preview.getTag()!=null);
        if(larger&&!full)title+=portrait!=0&&mask==null?"\nPreview only • no mask":"\nPreview only • source exceeds size limit";
        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(0xff202329);
        header.setPadding(dp(12),dp(10),dp(12),dp(10));
        ImageView thumbnail=new ImageView(this);
        thumbnail.setScaleType(ImageView.ScaleType.FIT_CENTER);
        thumbnail.setImageBitmap(result);
        thumbnail.setContentDescription("Export preview");
        header.addView(thumbnail,dp(72),dp(60));
        TextView caption=label(title,16,Color.WHITE);
        caption.setPadding(dp(12),0,0,0);
        header.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
        new android.app.AlertDialog.Builder(this).setCustomTitle(header)
            .setNeutralButton("Pending exports",(dialog,which)->recoverExports())
            .setItems(options,(d,i)->{if(i>=count)largeExport(i-count);else chooseOutput(i,result);}).show();
    }
    private static boolean encode(Bitmap image,int index,java.io.OutputStream stream){
        Bitmap.CompressFormat format=index==0?Bitmap.CompressFormat.PNG:index==1?Bitmap.CompressFormat.JPEG:
            android.os.Build.VERSION.SDK_INT<30?Bitmap.CompressFormat.WEBP:
            index==3?Bitmap.CompressFormat.WEBP_LOSSLESS:Bitmap.CompressFormat.WEBP_LOSSY;
        return image.compress(format,index==0?100:95,stream);
    }
    private java.io.File stageImage(int index,Bitmap image)throws java.io.IOException{
        if(image==null)throw new java.io.IOException("Export was interrupted");
        if(index==1&&image.hasAlpha()){
            Bitmap original=image;
            image=Bitmap.createBitmap(original.getWidth(),original.getHeight(),Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(image);c.drawColor(Color.WHITE);c.drawBitmap(original,0,0,null);
        }
        Bitmap output=image;
        return ExportQueue.stage(exportDir(),index,stream->encode(output,index,stream));
    }
    private int filter,strength=100;
    private void filters(){
        Bitmap photo=source;
        EditHistory.State settings=recipe();
        Bitmap[] tiles=new Bitmap[Filters.names.length];
        ArrayAdapter<String> choices=new ArrayAdapter<String>(this,android.R.layout.simple_list_item_single_choice,Filters.names){
            public View getView(int position,View recycled,ViewGroup parent){
                TextView row=(TextView)super.getView(position,recycled,parent);
                Bitmap tile=tiles[position];
                android.graphics.drawable.BitmapDrawable icon=null;
                if(tile!=null){
                    icon=new android.graphics.drawable.BitmapDrawable(getResources(),tile);
                    float scale=(float)dp(44)/Math.max(tile.getWidth(),tile.getHeight());
                    icon.setBounds(0,0,Math.max(1,Math.round(tile.getWidth()*scale)),Math.max(1,Math.round(tile.getHeight()*scale)));
                }
                row.setCompoundDrawablePadding(dp(12));
                row.setCompoundDrawablesRelative(icon,null,null,null);
                return row;
            }
        };
        android.app.AlertDialog picker=new android.app.AlertDialog.Builder(this).setTitle("Photo filters").setSingleChoiceItems(choices,filter,(dialog,index)->{
            dialog.dismiss();
            if(index==0){filter=0;render();return;}
            SeekBar bar=new SeekBar(this);
            bar.setMax(100);bar.setProgress(index==filter?strength:100);
            LinearLayout panel=new LinearLayout(this);
            panel.setOrientation(LinearLayout.VERTICAL);
            ImageView image=new ImageView(this);
            panel.addView(image,-1,dp(150));
            TextView hint=label("Preparing preview…",13,Color.WHITE);
            panel.addView(hint);
            panel.addView(bar);
            android.app.AlertDialog amount=new android.app.AlertDialog.Builder(this)
                .setTitle(Filters.names[index]+" • "+bar.getProgress()+"%").setView(panel)
                .setNeutralButton("Without filter",null)
                .setNegativeButton("Cancel",null).setPositiveButton("Apply",(d,i)->{
                    filter=index;strength=bar.getProgress();render();
                }).show();
            EditHistory.State current=recipe();
            Bitmap input=source;
            int w=input.getWidth(),h=input.getHeight();
            float scale=Math.min(1f,320f/Math.max(w,h));
            int tw=Math.max(1,Math.round(w*scale)),th=Math.max(1,Math.round(h*scale));
            Button comparison=amount.getButton(android.app.AlertDialog.BUTTON_NEUTRAL);
            Button apply=amount.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
            Filters.PreviewQueue queue=new Filters.PreviewQueue();
            class Preview {
                int[] sample,pixels;
                Bitmap output;
                void unavailable(){
                    queue.close();
                    if(amount.isShowing()&&!isDestroyed()&&!isFinishing()){
                        comparison.setVisibility(View.GONE);
                        apply.setEnabled(true);
                        bar.setEnabled(true);
                        amount.setTitle(Filters.names[index]+" • "+bar.getProgress()+"%");
                        image.setVisibility(View.GONE);
                        hint.setText("Preview unavailable • Apply to see edits");
                    }
                }
                void request(int value){
                    if(!queue.request(value))return;
                    worker.execute(()->{
                        try{
                            if(queue.cancelled())return;
                            if(sample==null){
                                Bitmap thumb=Bitmap.createScaledBitmap(input,tw,th,true);
                                sample=new int[tw*th];pixels=new int[tw*th];
                                thumb.getPixels(pixels,0,tw,0,0,tw,th);
                                double[] from=current.match>0?LookSample.extract(input):null;
                                ReferenceLook look=from!=null&&current.reference!=null?new ReferenceLook(from,current.reference):null;
                                StripRenderer.beforeFilter(pixels,sample,sample.length,tw,current,look);
                            }
                            if(queue.cancelled())return;
                            System.arraycopy(sample,0,pixels,0,sample.length);
                            Filters.apply(pixels,index,value);
                            runOnUiThread(()->{
                                if(isDestroyed()||isFinishing()||!amount.isShowing())return;
                                if(!queue.finish(value)){request(queue.latest());return;}
                                try{
                                    if(output==null){
                                        output=Bitmap.createBitmap(tw,th,Bitmap.Config.ARGB_8888);
                                        image.setImageBitmap(output);
                                        hint.setText(current.portrait==0?"Filter with current adjustments":"Color preview • portrait effect follows Apply");
                                    }
                                    output.setPixels(pixels,0,tw,0,0,tw,th);
                                    image.invalidate();
                                }catch(RuntimeException|OutOfMemoryError error){unavailable();}
                            });
                        }catch(RuntimeException|OutOfMemoryError error){runOnUiThread(this::unavailable);}
                    });
                }
            }
            Preview previewJob=new Preview();
            comparison.setOnClickListener(v->{
                boolean before=bar.isEnabled();
                bar.setEnabled(!before);
                apply.setEnabled(!before);
                comparison.setText(before?"With filter":"Without filter");
                amount.setTitle(before?"Without filter":Filters.names[index]+" • "+bar.getProgress()+"%");
                previewJob.request(before?0:bar.getProgress());
            });
            amount.setOnDismissListener(d->queue.close());
            previewJob.request(bar.getProgress());
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar b){}
                public void onStopTrackingTouch(SeekBar b){}
                public void onProgressChanged(SeekBar b,int n,boolean user){
                    amount.setTitle(Filters.names[index]+" • "+n+"%");
                    previewJob.request(n);
                }
            });
        }).show();
        java.util.concurrent.atomic.AtomicBoolean dismissed=new java.util.concurrent.atomic.AtomicBoolean();
        picker.setOnDismissListener(d->dismissed.set(true));
        worker.execute(()->{
            try{
                if(dismissed.get())return;
                float scale=Math.min(1f,96f/Math.max(photo.getWidth(),photo.getHeight()));
                int w=Math.max(1,Math.round(photo.getWidth()*scale)),h=Math.max(1,Math.round(photo.getHeight()*scale));
                Bitmap small=Bitmap.createScaledBitmap(photo,w,h,true);
                int[] base=new int[w*h],pixels=new int[w*h];
                small.getPixels(pixels,0,w,0,0,w,h);
                double[] from=settings.match>0?LookSample.extract(photo):null;
                ReferenceLook look=from!=null&&settings.reference!=null?new ReferenceLook(from,settings.reference):null;
                StripRenderer.beforeFilter(pixels,base,base.length,w,settings,look);
                Bitmap[] ready=new Bitmap[tiles.length];
                for(int i=0;i<ready.length;i++){
                    if(dismissed.get())return;
                    Filters.thumbnail(base,pixels,i,settings.filter,settings.strength);
                    ready[i]=Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
                }
                runOnUiThread(()->{
                    if(!picker.isShowing()||isDestroyed()||isFinishing())return;
                    System.arraycopy(ready,0,tiles,0,tiles.length);
                    choices.notifyDataSetChanged();
                });
            }catch(RuntimeException|OutOfMemoryError unavailable){
                // The text choices remain usable without thumbnails.
            }
        });
    }
    private void render(){
        if(busy)return;
        if(portrait!=0&&mask==null){runNative(false);return;}
        showEdit();lock(true,"Rendering preview…");
        EditHistory.State edits=recipe();
        Bitmap input=source,person=mask;
        worker.execute(()->{
            try{
                int w=input.getWidth(),h=input.getHeight();
                boolean adjust=edits.adjustsColor(defaults);
                Bitmap edited=adjust||edits.portrait!=0?input.copy(Bitmap.Config.ARGB_8888,true):input;
                if(edited==null)throw new IllegalStateException("Preview allocation failed");
                StripRenderer.Rows rows=new StripRenderer.Rows(){
                    public void read(int[] a,int y,int n){edited.getPixels(a,0,w,0,y,w,n);}
                    public void write(int[] a,int start,int y,int n){edited.setPixels(a,start,w,0,y,w,n);}
                };
                if(adjust){
                    double[] from=edits.match>0?LookSample.extract(input):null;
                    ReferenceLook look=from!=null&&edits.reference!=null?new ReferenceLook(from,edits.reference):null;
                    StripRenderer.render(rows,w,h,edits,look);
                }
                if(edits.portrait!=0){
                    if(person==null)throw new IllegalStateException("Missing portrait mask");
                    PortraitStrip.Map blur=edits.portrait==2?mapOf(Bitmap.createScaledBitmap(edited,
                        Math.max(1,w/32),Math.max(1,h/32),true)):null;
                    edited.setHasAlpha(true);
                    PortraitStrip.apply(rows,w,h,edits.portrait,mapOf(person),blur,false);
                }
                boolean unchanged=edited==input||edited.sameAs(input);
                runOnUiThread(()->{
                    result=unchanged?input:edited;preview.setImageBitmap(result);history.commit(edits);historyMove=0;
                    lock(false,unchanged?"No visible edits • try Filters or adjust a slider":"Drag to compare • "+edits.summary(defaults)+" • "+w+" × "+h);
                });
            }catch(RuntimeException|OutOfMemoryError error){
                runOnUiThread(()->{rollback("Edit failed • previous preview retained");});
            }
        });
    }
    protected void onActivityResult(int req,int code,Intent data){
        super.onActivityResult(req,code,data);
        if(code!=RESULT_OK||data==null){
            if(req>=10){
                java.io.File file=retry;retry=null;
                if(req<20&&code==RESULT_CANCELED&&file!=null){
                    lock(true,"Cancelling export…");
                    worker.execute(()->{
                        boolean removed=ExportQueue.cancelNew(file,req);
                        runOnUiThread(()->lock(false,removed?"Export cancelled":"Check Pending exports"));
                    });
                }else status.setText("Save or check stopped • review Pending exports");
            }
            return;
        }
        if(req>=10){
            java.io.File file=retry;retry=null;
            int base=req>=30?30:req>=20?20:10;
            if(file==null||ExportQueue.format(file)!=req-base||data.getData()==null){
                status.setText("Interrupted • check Pending exports");return;
            }
            if(base==30){
                lock(true,"Comparing saved file…");
                worker.execute(()->checkSaved(file,data.getData()));
                return;
            }
            lock(true,base==10?"Saving…":"Retrying export…");
            worker.execute(()->{
                ExitReport.mark(this,ExitTask.EXPORT);
                try{deliver(file,data.getData(),formats[ExportQueue.format(file)]);}
                finally{ExitReport.mark(this,null);}
            });
            return;
        }
        if(req==3&&data.getStringExtra("original")!=null)data.setData(android.net.Uri.parse(data.getStringExtra("original")));
        if(data.getData()==null)return;
        lock(true,"Opening…");
        worker.execute(()->{
            ExitReport.mark(this,ExitTask.editor(req));
            try{
                int[] dimensions=new int[2];
                android.app.ActivityManager manager=getSystemService(android.app.ActivityManager.class);
                android.app.ActivityManager.MemoryInfo memory=new android.app.ActivityManager.MemoryInfo();
                if(manager!=null)manager.getMemoryInfo(memory);
                boolean constrained=memory.lowMemory||(manager!=null&&manager.isLowRamDevice());
                Bitmap flat=PreviewPixels.open(req==4,constrained,limit->{
                    Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),data.getData()),(d,info,s)->{
                        d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                        d.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
                        int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                        dimensions[0]=w;dimensions[1]=h;
                        double scale=Math.min(1,(double)limit/Math.max(w,h));
                        d.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
                    });
                    if(req==4||b.getConfig()==Bitmap.Config.ARGB_8888)return b;
                    try{
                        Bitmap converted=b.copy(Bitmap.Config.ARGB_8888,false);
                        if(converted==null)throw new java.io.IOException();
                        return converted;
                    }finally{b.recycle();}
                });
                if(req==4){
                    double[] candidate;
                    try{candidate=LookSample.extract(flat);}
                    finally{flat.recycle();}
                    runOnUiThread(()->{
                        lock(false,candidate==null?"No visible colors in reference":"Reference ready");
                        if(candidate!=null&&!isDestroyed()&&!isFinishing())matchAmount(candidate);
                    });
                    return;
                }
                runOnUiThread(()->{
                    if(isDestroyed()||isFinishing())return;
                    originalUri=data.getData();originalWidth=dimensions[0];originalHeight=dimensions[1];
                    mask=null;portrait=0;match=0;reference=req==3?data.getDoubleArrayExtra("look"):null;
                    filter=0;strength=100;
                    for(int i=0;i<sliders.length;i++)sliders[i].setProgress(defaults[i]);
                    history.start(recipe());showEdit();source=result=flat;preview.setImageBitmap(flat);
                    lock(false,"Preview "+flat.getWidth()+" × "+flat.getHeight()+" • choose a filter or adjust a slider");
                    if(reference!=null)Toast.makeText(this,"Tap Match colors to try the camera reference",Toast.LENGTH_LONG).show();
                });
            }catch(OutOfMemoryError e){
                runOnUiThread(()->lock(false,"Low memory • try a smaller photo"));
            }catch(Exception e){runOnUiThread(()->lock(false,"Could not open this photo"));}
            finally{ExitReport.mark(this,null);}
        });
    }
    protected void onDestroy(){if(pending!=null)pending.close();worker.shutdown();super.onDestroy();}
}
