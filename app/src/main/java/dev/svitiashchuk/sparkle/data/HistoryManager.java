package dev.svitiashchuk.sparkle.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

public class HistoryManager {
    private static final String PREF_NAME = "SparkleHistory";
    private final SharedPreferences prefs;
    private String cachedDate = null;
    private long lastDateCheckTime = 0;

    public HistoryManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void addTime(String activity, int seconds) {
        String today = getTodayDate();
        String key = today + "_" + activity.toLowerCase();

        int currentSeconds = prefs.getInt(key, 0);
        prefs.edit().putInt(key, currentSeconds + seconds).apply();
    }

    public int getTimeSeconds(String activity) {
        String today = getTodayDate();
        String key = today + "_" + activity.toLowerCase();
        return prefs.getInt(key, 0);
    }

    public void resetToday() {
        prefs.edit().clear().apply();
    }

    private String getTodayDate() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }

    public void cleanOldHistory() {
        String todayPrefix = getTodayDate();
        Map<String, ?> allEntries = prefs.getAll();

        SharedPreferences.Editor editor = prefs.edit();
        boolean changed = false;

        for (String key : allEntries.keySet()) {
            if (key.contains("_") && !key.startsWith(todayPrefix)) {
                editor.remove(key);
                changed = true;
            }
        }

        if (changed) {
            editor.apply();
        }
    }
}