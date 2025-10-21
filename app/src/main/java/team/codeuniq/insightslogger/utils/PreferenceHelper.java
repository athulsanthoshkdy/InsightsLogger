package team.codeuniq.insightslogger.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferenceHelper {
    private static final String PREF_NAME = "InsightLoggerPrefs";
    private static final String KEY_USER_CONSENTED = "user_consented";
    private static final String KEY_LOGGING_ACTIVE = "logging_active";
    private static final String KEY_FIRST_RUN = "first_run";

    private static SharedPreferences getPreferences(Context context) {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static void setUserConsent(Context context, boolean consented) {
        getPreferences(context)
                .edit()
                .putBoolean(KEY_USER_CONSENTED, consented)
                .apply();
    }

    public static boolean hasUserConsented(Context context) {
        return getPreferences(context).getBoolean(KEY_USER_CONSENTED, false);
    }

    public static void setLoggingActive(Context context, boolean active) {
        getPreferences(context)
                .edit()
                .putBoolean(KEY_LOGGING_ACTIVE, active)
                .apply();
    }

    public static boolean wasLoggingActive(Context context) {
        return getPreferences(context).getBoolean(KEY_LOGGING_ACTIVE, false);
    }

    public static boolean isFirstRun(Context context) {
        return getPreferences(context).getBoolean(KEY_FIRST_RUN, true);
    }

    public static void setFirstRunComplete(Context context) {
        getPreferences(context)
                .edit()
                .putBoolean(KEY_FIRST_RUN, false)
                .apply();
    }
}