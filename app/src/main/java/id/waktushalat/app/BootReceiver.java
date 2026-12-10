package id.waktushalat.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            SharedPreferences p = context.getSharedPreferences("prayer_alarm", Context.MODE_PRIVATE);
            String timings = p.getString("timings", "");
            if (!timings.isEmpty()) PrayerAlarmReceiver.scheduleAll(context, timings,
                p.getBoolean("enabled", true), p.getBoolean("sound", true), p.getBoolean("vibrate", true));
        }
    }
}
