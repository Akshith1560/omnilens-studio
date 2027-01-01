package studio.omnilens.engine

import android.content.Context
import android.os.Build
import android.os.PowerManager

object DeviceHeat {
    @JvmStatic fun status(context: Context): Int {
        if (Build.VERSION.SDK_INT < 29) return -1
        return context.getSystemService(PowerManager::class.java)?.currentThermalStatus ?: -1
    }
    @JvmStatic fun hot(context: Context) = pause(status(context))
}
