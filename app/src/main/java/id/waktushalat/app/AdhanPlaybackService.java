package id.waktushalat.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;

public class AdhanPlaybackService extends Service {
    private MediaPlayer player;
    private static final String CHANNEL = "adhan_playback";
    @Override public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Pemutaran audio azan", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
        }
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String uriText = intent == null ? "" : intent.getStringExtra("audioUri");
        String label = intent == null ? "Azan" : intent.getStringExtra("label");
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        Notification n = b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Memutar audio azan")
            .setContentText(label == null ? "Waktu salat" : "Azan " + label).build();
        if (Build.VERSION.SDK_INT >= 29) startForeground(3999, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        else startForeground(3999, n);
        try {
            if (player != null) { player.release(); player = null; }
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            player.setDataSource(this, Uri.parse(uriText));
            player.setVolume(intent.getFloatExtra("volume", 1f), intent.getFloatExtra("volume", 1f));
            player.setOnCompletionListener(mp -> stopSelf());
            player.setOnErrorListener((mp, what, extra) -> { stopSelf(); return true; });
            player.prepare();
            player.start();
        } catch (Exception e) { stopSelf(); }
        return START_NOT_STICKY;
    }
    @Override public void onDestroy() {
        if (player != null) { try { if (player.isPlaying()) player.stop(); } catch (Exception ignored) {} player.release(); player = null; }
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
