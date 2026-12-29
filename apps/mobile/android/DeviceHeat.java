package studio.omnilens.engine;

import android.content.Context;
import android.os.Build;
import android.os.PowerManager;

final class DeviceHeat {
    static int status(Context context){
        if(Build.VERSION.SDK_INT<29)return -1;
        PowerManager power=context.getSystemService(PowerManager.class);
        return power==null?-1:power.getCurrentThermalStatus();
    }
    static boolean hot(Context context){return AnalysisPace.pause(status(context));}
}
