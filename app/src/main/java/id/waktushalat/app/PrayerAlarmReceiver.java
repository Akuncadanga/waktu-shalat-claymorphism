package id.waktushalat.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import org.json.JSONObject;
import java.util.Calendar;

public class PrayerAlarmReceiver extends BroadcastReceiver {
    static final String CHANNEL_SOUND = "prayer_sound";
    static final String CHANNEL_SILENT = "prayer_silent";

    public static void createChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
            Uri alarm = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            NotificationChannel sound = new NotificationChannel(CHANNEL_SOUND, "Pengingat waktu salat bersuara", NotificationManager.IMPORTANCE_HIGH);
            sound.setDescription("Notifikasi waktu salat");
            sound.setSound(alarm, new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
            NotificationChannel silent = new NotificationChannel(CHANNEL_SILENT, "Pengingat waktu salat senyap", NotificationManager.IMPORTANCE_HIGH);
            silent.setDescription("Notifikasi waktu salat tanpa suara");
            silent.setSound(null, null);
            nm.createNotificationChannel(sound);
            nm.createNotificationChannel(silent);
        }
    }

    public static void scheduleAll(Context c, String timingsJson, String configJson) {
        AlarmManager am = (AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        try {
            JSONObject all = new JSONObject(configJson);
            JSONObject timings = new JSONObject(timingsJson);
            String[] keys = {"Fajr","Dhuhr","Asr","Maghrib","Isha"};
            String[] labels = {"Subuh","Zuhur","Asar","Magrib","Isya"};
            Calendar now = Calendar.getInstance();
            for (int day=0; day<=2; day++) {
                for (int i=0;i<keys.length;i++) {
                    JSONObject cfg = all.optJSONObject(keys[i]);
                    int id = day*5+i;
                    if (cfg == null || !cfg.optBoolean("enabled", true)) {
                        am.cancel(makePending(c, i, day, labels[i], null));
                        continue;
                    }
                    String value = timings.optString(keys[i], "");
                    if (value.length()<5) continue;
                    int hour = Integer.parseInt(value.substring(0,2));
                    int minute = Integer.parseInt(value.substring(3,5));
                    Calendar at = (Calendar)now.clone();
                    at.add(Calendar.DAY_OF_YEAR, day);
                    at.set(Calendar.HOUR_OF_DAY, hour);
                    at.set(Calendar.MINUTE, minute);
                    at.set(Calendar.SECOND, 0);
                    at.set(Calendar.MILLISECOND, 0);
                    if (keys[i].equals("Fajr")) {
                        JSONObject tc = all.optJSONObject("Tahrim");
                        int tid = 15+day;
                        if (tc != null && tc.optBoolean("enabled", true)) {
                            Calendar tAt = (Calendar)at.clone();
                            tAt.add(Calendar.MINUTE, -10);
                            if (tAt.getTimeInMillis() > System.currentTimeMillis()+15000) {
                                scheduleOne(c, am, tid, tAt, "Tahrim sebelum Subuh", tc);
                            }
                        } else {
                            Intent cancel = new Intent(c, PrayerAlarmReceiver.class);
                            am.cancel(PendingIntent.getBroadcast(c, tid, cancel, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
                        }
                    }
                    if (at.getTimeInMillis() <= System.currentTimeMillis()+15000) continue;
                    scheduleOne(c, am, id, at, labels[i], cfg);
                }
            }
        } catch (Exception ignored) {}
    }

    private static void scheduleOne(Context c, AlarmManager am, int id, Calendar at, String label, JSONObject cfg) {
        Intent intent = new Intent(c, PrayerAlarmReceiver.class);
        intent.putExtra("label", label);
        intent.putExtra("sound", cfg.optBoolean("sound", true));
        intent.putExtra("vibrate", cfg.optBoolean("vibrate", true));
        intent.putExtra("audioUri", cfg.optString("audioUri", ""));
        intent.putExtra("volume", (float)cfg.optDouble("volume", 100) / 100f);
        intent.putExtra("id", id);
        PendingIntent pi = PendingIntent.getBroadcast(c, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (Build.VERSION.SDK_INT >= 23) {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.getTimeInMillis(), pi);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.getTimeInMillis(), pi);
        } else am.setExact(AlarmManager.RTC_WAKEUP, at.getTimeInMillis(), pi);
    }

    private static PendingIntent makePending(Context c, int prayer, int day, String label, String uri) {
        int id = day*5+prayer;
        Intent intent = new Intent(c, PrayerAlarmReceiver.class);
        intent.putExtra("label", label);
        return PendingIntent.getBroadcast(c, id, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @Override public void onReceive(Context context, Intent intent) {
        String label = intent.getStringExtra("label");
        boolean sound = intent.getBooleanExtra("sound", true);
        boolean vibrate = intent.getBooleanExtra("vibrate", true);
        String audioUri = intent.getStringExtra("audioUri");
        int id = intent.getIntExtra("id", 1);
        createChannel(context);
        String channel = sound && (audioUri == null || audioUri.isEmpty()) ? CHANNEL_SOUND : CHANNEL_SILENT;
        Intent open = new Intent(context, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(context, channel) : new Notification.Builder(context);
        b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Waktu salat telah tiba")
            .setContentText("Sekarang waktu " + (label == null ? "salat" : label))
            .setAutoCancel(true).setContentIntent(content)
            .setCategory(Notification.CATEGORY_ALARM).setPriority(Notification.PRIORITY_HIGH);
        if (Build.VERSION.SDK_INT < 26 && sound && (audioUri == null || audioUri.isEmpty())) b.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
        if (Build.VERSION.SDK_INT < 26 && vibrate) b.setVibrate(new long[]{0,400,250,400});
        NotificationManager nm = (NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.notify(2000+id, b.build());
        if (vibrate) {
            try {
                Vibrator v = (Vibrator)context.getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null && Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createWaveform(new long[]{0,400,250,400}, -1));
            } catch (Exception ignored) {}
        }
        if (sound && audioUri != null && !audioUri.isEmpty()) {
            Intent play = new Intent(context, AdhanPlaybackService.class);
            play.putExtra("audioUri", audioUri);
            play.putExtra("label", label);
            play.putExtra("notificationId", 3000+id);
            play.putExtra("volume", intent.getFloatExtra("volume", 1f));
            try {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(play);
                else context.startService(play);
            } catch (Exception ignored) {}
        }
        // Recreate the next two days of alarms from saved data after a delivery.
        android.content.SharedPreferences prefs = context.getSharedPreferences("prayer_alarm", Context.MODE_PRIVATE);
        String timings = prefs.getString("timings", "");
        String config = prefs.getString("config", "");
        if (!timings.isEmpty() && !config.isEmpty()) scheduleAll(context, timings, config);
    }
}
