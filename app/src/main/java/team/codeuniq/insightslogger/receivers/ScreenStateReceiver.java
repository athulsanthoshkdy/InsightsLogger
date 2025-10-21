package team.codeuniq.insightslogger.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import team.codeuniq.insightslogger.services.LoggingService;

public class ScreenStateReceiver extends BroadcastReceiver {
    private static final String TAG = "ScreenStateReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        Log.d(TAG, "Received action: " + action);

        if (action != null) {
            // Notify the logging service about screen events
            Intent serviceIntent = new Intent(context, LoggingService.class);
            serviceIntent.putExtra("screen_event", action);

            try {
                context.startForegroundService(serviceIntent);
            } catch (IllegalStateException e) {
                // Service might not be running, which is okay
                Log.d(TAG, "Service not running: " + e.getMessage());
            }
        }
    }
}