
package id.waktushalat.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {

            SharedPreferences prefs =
                context.getSharedPreferences(
                    "prayer_alarm",
                    Context.MODE_PRIVATE
                );

            String timings = prefs.getString("timings", "");
            String config = prefs.getString("config", "");

            if (!timings.isEmpty() && !config.isEmpty()) {
                PrayerAlarmReceiver.scheduleAll(
                    context,
                    timings,
                    config
                );
            }
        }
    }
}
