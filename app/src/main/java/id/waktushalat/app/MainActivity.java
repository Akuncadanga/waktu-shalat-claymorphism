
package id.waktushalat.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.GeolocationPermissions;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity implements SensorEventListener {

    private static final int LOCATION_REQUEST = 41;
    private static final int NOTIFICATION_REQUEST = 42;
    private static final int AUDIO_REQUEST = 43;

    private WebView web;
    private GeolocationPermissions.Callback geoCallback;
    private String geoOrigin;
    private String pendingAudioKey;

    private SensorManager sensorManager;
    private Sensor rotationSensor;
    private final float[] rotation = new float[9];
    private final float[] orientation = new float[3];

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(0xFF76B98C);
        getWindow().setNavigationBarColor(0xFF263B30);

        web = new WebView(this);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setGeolocationEnabled(true);

        web.addJavascriptInterface(new PrayerBridge(this), "PrayerBridge");
        web.setWebViewClient(new WebViewClient());

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(
                String origin,
                GeolocationPermissions.Callback callback
            ) {
                geoOrigin = origin;
                geoCallback = callback;

                if (hasLocationPermission()) {
                    callback.invoke(origin, true, false);
                } else {
                    requestPermissions(
                        new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        },
                        LOCATION_REQUEST
                    );
                }
            }
        });

        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        rotationSensor = sensorManager.getDefaultSensor(
            Sensor.TYPE_ROTATION_VECTOR
        );

        PrayerAlarmReceiver.createChannel(this);
        requestAlarmPermissions();
    }

    private void requestAlarmPermissions() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                NOTIFICATION_REQUEST
            );
        }

        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager am =
                (AlarmManager) getSystemService(ALARM_SERVICE);

            if (!am.canScheduleExactAlarms()) {
                try {
                    startActivity(
                        new Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + getPackageName())
                        )
                    );
                } catch (Exception ignored) {
                }
            }
        }
    }

    private boolean hasLocationPermission() {
        return checkSelfPermission(
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        || checkSelfPermission(
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode,
        String[] permissions,
        int[] results
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, results);

        if (requestCode == LOCATION_REQUEST && geoCallback != null) {
            boolean granted = hasLocationPermission();
            geoCallback.invoke(geoOrigin, granted, false);
            geoCallback = null;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (rotationSensor != null) {
            sensorManager.registerListener(
                this,
                rotationSensor,
                SensorManager.SENSOR_DELAY_UI
            );
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    public class PrayerBridge {
        private final MainActivity activity;

        PrayerBridge(MainActivity a) {
            activity = a;
        }

        @JavascriptInterface
        public void schedule(String timingsJson, String configJson) {
            SharedPreferences prefs =
                activity.getSharedPreferences(
                    "prayer_alarm",
                    Context.MODE_PRIVATE
                );

            prefs.edit()
                .putString("timings", timingsJson)
                .putString("config", configJson)
                .apply();

            PrayerAlarmReceiver.scheduleAll(
                activity.getApplicationContext(),
                timingsJson,
                configJson
            );
        }

        @JavascriptInterface
        public void chooseAudio(String prayerKey) {
            activity.runOnUiThread(() -> {
                pendingAudioKey = prayerKey;

                Intent intent = new Intent(
                    Intent.ACTION_OPEN_DOCUMENT
                );

                intent.setType("audio/*");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                );

                activity.startActivityForResult(intent, AUDIO_REQUEST);
            });
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == AUDIO_REQUEST &&
            resultCode == RESULT_OK &&
            data != null &&
            data.getData() != null) {

            Uri uri = data.getData();

            try {
                getContentResolver().takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                );
            } catch (Exception ignored) {
            }

            if (web != null && pendingAudioKey != null) {
                String key = pendingAudioKey.replace("\\", "\\\\")
                    .replace("'", "\\'");

                String audioUri = uri.toString()
                    .replace("\\", "\\\\")
                    .replace("'", "\\'");

                web.evaluateJavascript(
                    "window.onAudioPicked('" + key + "','" +
                    audioUri + "')",
                    null
                );
            }
        }

        pendingAudioKey = null;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(
                rotation,
                event.values
            );

            SensorManager.getOrientation(rotation, orientation);

            final float degrees = (float) (
                (Math.toDegrees(orientation[0]) + 360.0) % 360.0
            );

            if (web != null) {
                web.post(() -> web.evaluateJavascript(
                    "window.setDeviceHeading && window.setDeviceHeading(" +
                    degrees + ")",
                    null
                ));
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
