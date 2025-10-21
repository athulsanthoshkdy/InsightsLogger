package team.codeuniq.insightslogger.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import team.codeuniq.insightslogger.services.LoggingService;
import team.codeuniq.insightslogger.utils.PreferenceHelper;

public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.d(TAG, "Device booted");

            // Only restart logging if user has consented and logging was active
            //if (PreferenceHelper.hasUserConsented(context) &&
                //PreferenceHelper.wasLoggingActive(context)) {

                //Log.d(TAG, "User consented and logging was active - ready for restart");
                // Note: Starting foreground service after boot requires special handling
                // This is handled in MainActivity when the app is opened
            //}

            // In BootReceiver.java, onReceive(Context context, Intent intent):
            if (PreferenceHelper.hasUserConsented(context)
                    && PreferenceHelper.wasLoggingActive(context)) {
                Intent serviceIntent = new Intent(context, LoggingService.class);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent);
                } else {
                    context.startService(serviceIntent);
                }
            }
        }
    }
}