package studio.omnilens.engine;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.nio.ByteBuffer;
import java.io.OutputStream;
import java.util.concurrent.*;

public final class Lab extends Activity {
    static native double process(ByteBuffer rgba,int w,int h,float ev,float sat,float grade,float detail);
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final SeekBar[] sliders=new SeekBar[4];
    private final String[] names={"Exposure","Saturation","Cross film","Detail"};
    private final int[] defaults={50,50,0,0};
    private Bitmap source,result,mask;
    private int portrait;
    private Button compare;
    private void showEdit(){
        preview.setTag(null);compare.setText("Show original");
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
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xff0e1014);
        root.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(dp(14),i.getSystemWindowInsetTop()+dp(6),dp(14),i.getSystemWindowInsetBottom()+dp(8));return i;
        });
        setContentView(root);
        LinearLayout header=row();
        TextView title=label("OmniLens",25,Color.WHITE);title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title,new LinearLayout.LayoutParams(0,-1,1));
        header.addView(label("STUDIO   /   02",12,orange));
        preview=new ImageView(this);preview.setBackgroundColor(Color.BLACK);
        preview.setContentDescription("Processed image preview");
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
            boolean original=preview.getTag()==null;
            preview.setImageBitmap(original?source:result);preview.setTag(original?Boolean.TRUE:null);
            compare.setText(original?"Show edits":"Show original");
            status.setText(source==result?"Edited preview unchanged • adjust a slider":original?"Original preview • Save PNG still saves edits":"Edited preview • original file unchanged");
        });
        button(controls,"Reset",false,v->{
            portrait=0;showEdit();for(int i=0;i<4;i++)sliders[i].setProgress(defaults[i]);render();
        });
        button(controls,"4K test",false,v->new Job(true).start());
        LinearLayout effects=row();
        button(effects,"AI portrait",false,v->new android.app.AlertDialog.Builder(this).setTitle("On-device portrait").setItems(new String[]{"Off","Cut out person","Blur background","Color pop"},(dialog,index)->{portrait=index;showEdit();render();}).show());
        button(effects,"Camera",true,v->startActivityForResult(new Intent(this,Capture.class),3));
        LinearLayout actions=row();
        button(actions,"Open photo",false,v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),1));
        button(actions,"Save PNG",true,v->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("image/png").putExtra(Intent.EXTRA_TITLE,"OmniLens.png"),2));
        source=Bitmap.createBitmap(900,600,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(source);Paint paint=new Paint();
        paint.setShader(new LinearGradient(0,0,900,0,new int[]{0xff25284b,0xff386ec9,0xff21b697,0xffe5c66d,0xffed6237,0xff7e2942},null,Shader.TileMode.CLAMP));
        c.drawPaint(paint);paint.setShader(null);
        for(int i=0;i<12;i++){int x=i*255/11;paint.setColor(Color.rgb(x,x,x));c.drawRect(i*75,490,(i+1)*75,600,paint);}
        paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);
        for(int i=0;i<8;i++)c.drawCircle(450,245,40+i*22,paint);
        result=source;preview.setImageBitmap(source);
    }
    private void lock(boolean value,String msg){
        busy=value;status.setText(msg);
        for(SeekBar bar:sliders)bar.setEnabled(!value);
    }
    private Job pending;
    private final class Job implements android.content.ServiceConnection {
        final boolean benchmark;
        final android.os.Handler handler=new android.os.Handler(getMainLooper());
        final Runnable timeout=()->finish(new Bundle());
        boolean bound;
        Job(boolean test){benchmark=test;}
        void start(){
            pending=this;
            lock(true,benchmark?"Testing 4K GPU performance…":"Looking for a person…");
            try{bound=bindService(new Intent(Lab.this,NativeWorker.class),this,BIND_AUTO_CREATE);}
            catch(RuntimeException ignored){}
            if(bound)handler.postDelayed(timeout,60000);else timeout.run();
        }
        public void onServiceConnected(android.content.ComponentName name,android.os.IBinder binder){
            if(pending!=this)return;
            android.os.Message msg=android.os.Message.obtain();
            msg.replyTo=new android.os.Messenger(new android.os.Handler(getMainLooper(),reply->{
                finish(reply.getData());return true;
            }));
            try{
                if(!benchmark)msg.getData().putParcelable("image",Bitmap.createScaledBitmap(source,256,256,true));
                new android.os.Messenger(binder).send(msg);
            }catch(android.os.RemoteException|RuntimeException|OutOfMemoryError error){timeout.run();}
        }
        public void onServiceDisconnected(android.content.ComponentName name){timeout.run();}
        public void onBindingDied(android.content.ComponentName name){timeout.run();}
        void close(){
            handler.removeCallbacks(timeout);
            if(bound)unbindService(this);
            pending=null;
        }
        void finish(Bundle data){
            if(pending!=this)return;
            close();
            if(benchmark){
                double ms=data.getDouble("ms",-1);
                lock(false,ms>0?String.format("4K median %.2f ms • %s",ms,ms<16.6?"Pass":"Over budget"):"4K test unavailable • editing still works");
            }else{
                mask=data.getParcelable("mask");
                if(mask==null){portrait=0;lock(false,"Portrait unavailable • try a clear person photo");}
                else{busy=false;render();}
            }
        }
    }
    private void render(){
        if(busy)return;
        if(portrait!=0&&mask==null){new Job(false).start();return;}
        showEdit();lock(true,"Rendering preview…");
        float ev=(sliders[0].getProgress()-50)*0.06f,sat=sliders[1].getProgress()/50f,grade=sliders[2].getProgress()/100f,detail=sliders[3].getProgress()/100f;
        worker.execute(()->{
            try{
                int w=source.getWidth(),h=source.getHeight();
                Bitmap output=source;
                if(ev!=0||sat!=1||grade!=0||detail!=0){
                    int[] pixels=new int[w*h];
                    source.getPixels(pixels,0,w,0,0,w,h);
                    PreviewPixels.edit(pixels,w,ev,sat,grade,detail);
                    output=Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
                }
                Bitmap edited=portrait==0?output:Portrait.apply(output,mask,portrait);
                runOnUiThread(()->{
                    result=edited;preview.setImageBitmap(result);
                    lock(false,result==source?"Edited preview unchanged • adjust a slider":"Edited preview • Save PNG exports "+w+" × "+h);
                });
            }catch(RuntimeException|OutOfMemoryError error){
                runOnUiThread(()->{portrait=0;preview.setImageBitmap(result);lock(false,"Edit failed • previous preview retained");});
            }
        });
    }
    protected void onActivityResult(int req,int code,Intent data){
        super.onActivityResult(req,code,data);
        if(code!=RESULT_OK||data==null)return;
        if(req==3&&data.getStringExtra("original")!=null)data.setData(android.net.Uri.parse(data.getStringExtra("original")));
        if(data.getData()==null)return;
        lock(true,req!=2?"Opening…":"Saving…");
        worker.execute(()->{
            try{
                if(req!=2){
                    Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),data.getData()),(d,info,s)->{
                        d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                        d.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
                        int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                        double scale=Math.min(1,1600.0/Math.max(w,h));
                        d.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
                    });
                    Bitmap flat=Bitmap.createBitmap(b.getWidth(),b.getHeight(),Bitmap.Config.ARGB_8888);
                    Canvas canvas=new Canvas(flat);canvas.drawColor(Color.BLACK);canvas.drawBitmap(b,0,0,null);
                    runOnUiThread(()->{mask=null;portrait=0;showEdit();source=result=flat;preview.setImageBitmap(flat);lock(false,"Edited preview • move a slider to compare");render();});
                }else{
                    try(OutputStream stream=getContentResolver().openOutputStream(data.getData())){
                        if(!result.compress(Bitmap.CompressFormat.PNG,100,stream))throw new java.io.IOException();
                    }
                    runOnUiThread(()->{
                        String msg="PNG saved • "+result.getWidth()+" × "+result.getHeight();
                        lock(false,msg);
                        Toast.makeText(this,msg,Toast.LENGTH_LONG).show();
                    });
                }
            }catch(Exception|OutOfMemoryError e){runOnUiThread(()->lock(false,"Could not open or save this file"));}
        });
    }
    protected void onDestroy(){if(pending!=null)pending.close();worker.shutdown();super.onDestroy();}
}
