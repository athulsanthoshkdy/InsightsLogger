package team.codeuniq.insightslogger.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import team.codeuniq.insightslogger.R;
import team.codeuniq.insightslogger.activities.MainActivity;
import team.codeuniq.insightslogger.models.LogEvent;
import team.codeuniq.insightslogger.utils.PermissionHelper;

import java.util.List;
import java.util.UUID;

public class LoggingService extends Service {
    private static final String TAG = "LoggingService";
    private static final String CHANNEL_ID = "LoggingServiceChannel";
    private static final int NOTIFICATION_ID = 1001;
    private static final long LOGGING_INTERVAL = 30000; // 30 seconds

    private Handler handler;
    private Runnable loggingRunnable;
    private DatabaseReference userRef;
    private String sessionId;
    private boolean isScreenOn = true;
    private LocationManager locationManager;
    private int eventCount = 0;

    private FirebaseAuth.AuthStateListener authListener;

    private BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) {
                logBatteryEvent(intent);
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();

        handler = new Handler(Looper.getMainLooper());
        sessionId = UUID.randomUUID().toString();

        setupLocationListener();
        registerReceivers();

        FirebaseAuth auth = FirebaseAuth.getInstance();
        authListener = firebaseAuth -> {
            FirebaseUser user = firebaseAuth.getCurrentUser();
            if (user != null) {
                setupFirebaseReference(user.getUid());
                startPeriodicLogging();
                startForegroundService();
                auth.removeAuthStateListener(authListener);
            } else {
                Log.w(TAG, "Firebase user is null, waiting for authentication...");
            }
        };
        auth.addAuthStateListener(authListener);

        Log.d(TAG, "LoggingService created");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String screenEvent = null;
        if (intent != null) {
            screenEvent = intent.getStringExtra("screen_event");
        }
        if (screenEvent != null) {
            logScreenEvent(screenEvent);
        }

        // If userRef is already set (user authenticated), start foreground and periodic logging immediately
        if (userRef != null) {
            startForegroundService();
            if (loggingRunnable == null) {
                startPeriodicLogging();
            }
        }
        return START_STICKY;
    }

    private void setupFirebaseReference(String userId) {
        userRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(userId)
                .child("sessions")
                .child(sessionId);

        userRef.child("started_at").setValue(System.currentTimeMillis());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Insight Logger Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Background data collection service");

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void startForegroundService() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE
        );

        String contentText = isScreenOn ?
                "Collecting behavioral data (" + eventCount + " events)" :
                "Paused - Screen is off";

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("InsightLogger Active")
                .setContentText(contentText)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();

        startForeground(NOTIFICATION_ID, notification);
    }

    private void startPeriodicLogging() {
        loggingRunnable = new Runnable() {
            @Override
            public void run() {
                if (isScreenOn && userRef != null) {
                    performDataCollection();
                    startForegroundService(); // Update notification
                }
                handler.postDelayed(this, LOGGING_INTERVAL);
            }
        };
        handler.post(loggingRunnable);
    }

    private void performDataCollection() {
        try {
            logAppUsage();
            logConnectivityStatus();
            logLocationData();
        } catch (Exception e) {
            Log.e(TAG, "Error during data collection", e);
        }
    }

    private void logAppUsage() {
        if (!PermissionHelper.hasUsageStatsPermission(this)) {
            return;
        }

        UsageStatsManager usageManager = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
        long currentTime = System.currentTimeMillis();
        long startTime = currentTime - LOGGING_INTERVAL;

        List<UsageStats> usageStatsList = usageManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY, startTime, currentTime
        );

        for (UsageStats usageStats : usageStatsList) {
            if (usageStats.getLastTimeUsed() > startTime) {
                LogEvent event = new LogEvent();
                event.type = "APP_USAGE";
                event.packageName = usageStats.getPackageName();
                event.timestamp = usageStats.getLastTimeUsed();
                event.totalTimeInForeground = usageStats.getTotalTimeInForeground();

                logEvent(event);
            }
        }
    }

    private void logConnectivityStatus() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        NetworkInfo activeNetwork = cm.getActiveNetworkInfo();

        LogEvent event = new LogEvent();
        event.type = "CONNECTIVITY";
        event.timestamp = System.currentTimeMillis();

        if (activeNetwork != null && activeNetwork.isConnected()) {
            if (activeNetwork.getType() == ConnectivityManager.TYPE_WIFI) {
                event.connectivity = "WIFI";
            } else if (activeNetwork.getType() == ConnectivityManager.TYPE_MOBILE) {
                event.connectivity = "MOBILE";
            } else {
                event.connectivity = "OTHER";
            }
        } else {
            event.connectivity = "OFFLINE";
        }

        logEvent(event);
    }

    private void logLocationData() {
        if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        if (locationManager != null) {
            Location lastKnownLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (lastKnownLocation != null) {
                LogEvent event = new LogEvent();
                event.type = "LOCATION";
                event.timestamp = System.currentTimeMillis();
                event.latitude = lastKnownLocation.getLatitude();
                event.longitude = lastKnownLocation.getLongitude();
                event.locationAccuracy = lastKnownLocation.getAccuracy();

                logEvent(event);
            }
        }
    }

    private void logBatteryEvent(Intent batteryIntent) {
        int level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        int status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING;

        float batteryPct = level * 100 / (float) scale;

        LogEvent event = new LogEvent();
        event.type = "BATTERY";
        event.timestamp = System.currentTimeMillis();
        event.batteryLevel = (int) batteryPct;
        event.isCharging = isCharging;

        logEvent(event);
    }

    public void logScreenEvent(String action) {
        LogEvent event = new LogEvent();
        event.type = action.replace("android.intent.action.", "");
        event.timestamp = System.currentTimeMillis();

        if ("SCREEN_OFF".equals(event.type)) {
            isScreenOn = false;
        } else if ("SCREEN_ON".equals(event.type) || "USER_PRESENT".equals(event.type)) {
            isScreenOn = true;
        }

        logEvent(event);
    }

    private void logEvent(LogEvent event) {
        if (userRef != null) {
            String eventId = UUID.randomUUID().toString();
            userRef.child("events").child(eventId).setValue(event.toMap())
                    .addOnSuccessListener(aVoid -> eventCount++)
                    .addOnFailureListener(e -> Log.e(TAG, "Failed to log event", e));
        }
    }

    private void setupLocationListener() {
        if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
    }

    private void registerReceivers() {
        IntentFilter batteryFilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(batteryReceiver, batteryFilter);
    }

    @Override
    public void onDestroy() {
        if (authListener != null) {
            FirebaseAuth.getInstance().removeAuthStateListener(authListener);
        }
        if (handler != null && loggingRunnable != null) {
            handler.removeCallbacks(loggingRunnable);
        }

        try {
            unregisterReceiver(batteryReceiver);
        } catch (IllegalArgumentException e) {
            // Receiver was not registered
        }

        Log.d(TAG, "LoggingService destroyed");
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null; // We don't provide binding
    }
}
