package studio.omnilens.engine;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.os.Build;
import java.text.DateFormat;
import java.util.Date;

final class ExitReport {
    static void mark(Context context,ExitTask task){
        if(Build.VERSION.SDK_INT<30)return;
        try{
            ActivityManager manager=context.getSystemService(ActivityManager.class);
            if(manager!=null)manager.setProcessStateSummary(task==null?null:task.summary());
        }catch(RuntimeException ignored){
            // Android may rate-limit summaries. Diagnostics must never stop an edit.
        }
    }
    static String read(Context context){
        if(Build.VERSION.SDK_INT<30)return "Android 11 or later is required for exit history.";
        try{
            ActivityManager manager=context.getSystemService(ActivityManager.class);
            if(manager==null)return "Android exit history is unavailable.";
            DateFormat time=DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT);
            StringBuilder report=new StringBuilder();
            int count=0;
            for(ApplicationExitInfo e:manager.getHistoricalProcessExitReasons(context.getPackageName(),0,32)){
                String reason;
                switch(e.getReason()){
                    case ApplicationExitInfo.REASON_CRASH:reason="App crash";break;
                    case ApplicationExitInfo.REASON_CRASH_NATIVE:reason="Native crash";break;
                    case ApplicationExitInfo.REASON_ANR:reason="Stopped responding";break;
                    case ApplicationExitInfo.REASON_LOW_MEMORY:reason="Low memory";break;
                    case ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE:reason="Resource limit";break;
                    case ApplicationExitInfo.REASON_SIGNALED:reason="Stopped by signal "+e.getStatus();break;
                    default:continue;
                }
                String role=(context.getPackageName()+":native_jobs").equals(e.getProcessName())?
                    "4K / portrait worker":"Studio";
                String task=ExitTask.describe(e.getProcessStateSummary());
                if(!task.isEmpty())role+=" • Last reported task: "+task;
                report.append(time.format(new Date(e.getTimestamp()))).append(" • ").append(role)
                      .append("\n").append(reason).append("\n\n");
                if(++count==5)break;
            }
            if(count==0)return "No matching failures in the available Android history. Some exits may be missing.";
            return report.append("Records may include older builds. Task labels may be stale and do not establish the cause.").toString();
        }catch(RuntimeException unavailable){return "Android could not provide exit history.";}
    }
}
