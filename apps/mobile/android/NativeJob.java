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
        final Runnable timeout=()->fail(NativeFailure.TIMEOUT);
        void fail(NativeFailure reason){
            Bundle data=new Bundle();
            data.putString("failure",reason.name());
            finish(data);
        }
        boolean bound;
        void start(){
            try{bound=owner.bindService(new Intent(owner,NativeWorker.class),this,android.content.Context.BIND_AUTO_CREATE);}
            catch(RuntimeException ignored){}
            if(bound)handler.postDelayed(timeout,60000);else fail(NativeFailure.START);
        }
        public void onServiceConnected(android.content.ComponentName name,android.os.IBinder binder){
            if(closed)return;
            android.os.Message msg=android.os.Message.obtain();
            msg.replyTo=new android.os.Messenger(new android.os.Handler(android.os.Looper.getMainLooper(),reply->{
                Bundle data;
                try{
                    data=reply.getData();
                    // Unparcel before entering the editor callback.
                    data.getString("failure");
                    if(source!=null)data.getParcelable("mask");
                }catch(OutOfMemoryError error){fail(NativeFailure.MEMORY);return true;}
                catch(RuntimeException error){fail(NativeFailure.TRANSFER);return true;}
                finish(data);return true;
            }));
            try{
                if(source!=null)msg.getData().putParcelable("image",Bitmap.createScaledBitmap(source,256,256,true));
                new android.os.Messenger(binder).send(msg);
            }catch(OutOfMemoryError error){fail(NativeFailure.MEMORY);}
            catch(android.os.RemoteException|RuntimeException error){fail(NativeFailure.TRANSFER);}
        }
        public void onNullBinding(android.content.ComponentName name){fail(NativeFailure.START);}
        public void onServiceDisconnected(android.content.ComponentName name){fail(NativeFailure.STOPPED);}
        public void onBindingDied(android.content.ComponentName name){fail(NativeFailure.STOPPED);}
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
