package studio.omnilens.engine;

import android.app.Service;
import android.content.Intent;
import android.os.*;
import android.graphics.Bitmap;

// Only the small portrait input and mask cross Binder. Never send the full photo.
public final class NativeWorker extends Service {
    private final HandlerThread thread=new HandlerThread("native-jobs");
    private Messenger inbox;
    public void onCreate(){
        super.onCreate();
        thread.start();
        inbox=new Messenger(new Handler(thread.getLooper(),request->{
            Message response=Message.obtain();
            Bundle data=new Bundle();
            try{
                Bitmap image=request.getData().getParcelable("image");
                ExitReport.mark(this,image==null?ExitTask.BENCHMARK:ExitTask.PORTRAIT);
                if(image==null){
                    android.app.ActivityManager manager=getSystemService(android.app.ActivityManager.class);
                    android.app.ActivityManager.MemoryInfo memory=new android.app.ActivityManager.MemoryInfo();
                    if(manager!=null)manager.getMemoryInfo(memory);
                    if(manager==null){
                        data.putString("failure",NativeFailure.START.name());
                    }else if(!NativeFailure.benchmarkFits(memory.lowMemory,memory.availMem,memory.threshold)){
                        data.putString("failure",NativeFailure.MEMORY.name());
                    }else{
                        System.loadLibrary("core_engine");
                        data.putDouble("ms",Lab.process(null,0,0,0,0,0,0));
                    }
                }else data.putParcelable("mask",Portrait.mask(this,image));
            }catch(Portrait.InvalidModel e){
                data.putString("failure",NativeFailure.MODEL.name());
            }catch(Portrait.NoSubject e){
                data.putString("failure",NativeFailure.SUBJECT.name());
            }catch(Exception|LinkageError|OutOfMemoryError e){
                NativeFailure reason=e instanceof OutOfMemoryError?NativeFailure.MEMORY:
                    e instanceof LinkageError?NativeFailure.LIBRARY:NativeFailure.PROCESS;
                data.putString("failure",reason.name());
                android.util.Log.e("OmniLens","Native task failed",e);
            }finally{ExitReport.mark(this,null);}
            response.setData(data);
            try{request.replyTo.send(response);}catch(RemoteException ignored){}
            return true;
        }));
    }
    public IBinder onBind(Intent intent){return inbox.getBinder();}
    public void onDestroy(){thread.quitSafely();super.onDestroy();}
}
