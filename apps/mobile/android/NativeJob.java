package studio.omnilens.engine;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;

final class NativeJob implements android.content.ServiceConnection {
        final android.app.Activity owner;
        final Bitmap source;
        final java.util.function.Consumer<Bundle> callback;
        boolean closed;
        NativeJob(android.app.Activity owner,Bitmap source,java.util.function.Consumer<Bundle> callback){
            this.owner=owner;this.source=source;this.callback=callback;
        }
        final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable timeout=()->finish(new Bundle());
        boolean bound;
        void start(){
            try{bound=owner.bindService(new Intent(owner,NativeWorker.class),this,android.content.Context.BIND_AUTO_CREATE);}
            catch(RuntimeException ignored){}
            if(bound)handler.postDelayed(timeout,60000);else timeout.run();
        }
        public void onServiceConnected(android.content.ComponentName name,android.os.IBinder binder){
            if(closed)return;
            android.os.Message msg=android.os.Message.obtain();
            msg.replyTo=new android.os.Messenger(new android.os.Handler(android.os.Looper.getMainLooper(),reply->{
                finish(reply.getData());return true;
            }));
            try{
                if(source!=null)msg.getData().putParcelable("image",Bitmap.createScaledBitmap(source,256,256,true));
                new android.os.Messenger(binder).send(msg);
            }catch(android.os.RemoteException|RuntimeException|OutOfMemoryError error){timeout.run();}
        }
        public void onServiceDisconnected(android.content.ComponentName name){timeout.run();}
        public void onBindingDied(android.content.ComponentName name){timeout.run();}
        void close(){
            handler.removeCallbacks(timeout);
            if(bound&&!closed)owner.unbindService(this);
            closed=true;
        }
        void finish(Bundle data){
            if(closed)return;
            close();
            callback.accept(data);
        }
}
