package com.example.mockgpsfav;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;

public class MockLocationService extends Service {

    public static final String EXTRA_LAT = "extra_lat";
    public static final String EXTRA_LNG = "extra_lng";
    public static final String EXTRA_NAME = "extra_name";
    private static final String CHANNEL_ID = "mock_gps_channel";
    private static final int NOTIF_ID = 1001;

    private LocationManager locationManager;
    private Handler handler;
    private Runnable mockRunnable;

    private double currentLat = 27.729149;
    private double currentLng = 30.8316;
    private String currentName = "الموقع المحدد";

    @Override
    public void onCreate() {
        super.onCreate();
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        handler = new Handler(Looper.getMainLooper());
        createNotificationChannel();
        setupTestProviders();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            currentLat = intent.getDoubleExtra(EXTRA_LAT, currentLat);
            currentLng = intent.getDoubleExtra(EXTRA_LNG, currentLng);
            String n = intent.getStringExtra(EXTRA_NAME);
            if (n != null && !n.trim().isEmpty()) {
                currentName = n.trim();
            }
        }

        startForeground(NOTIF_ID, buildNotification());
        startMockLoop();
        return START_STICKY;
    }

    private void setupTestProviders() {
        if (locationManager == null) return;
        String[] providers = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER};
        for (String p : providers) {
            try {
                locationManager.addTestProvider(
                        p,
                        false, false, false, false, true, true, true,
                        Criteria.POWER_LOW,
                        Criteria.ACCURACY_FINE
                );
                locationManager.setTestProviderEnabled(p, true);
            } catch (Exception ignored) {
            }
        }
    }

    private void startMockLoop() {
        if (mockRunnable != null) {
            handler.removeCallbacks(mockRunnable);
        }
        mockRunnable = new Runnable() {
            @Override
            public void run() {
                pushMockLocation(currentLat, currentLng);
                handler.postDelayed(this, 1000);
            }
        };
        handler.post(mockRunnable);
    }

    private void pushMockLocation(double lat, double lng) {
        if (locationManager == null) return;
        String[] providers = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER};
        for (String p : providers) {
            try {
                Location loc = new Location(p);
                loc.setLatitude(lat);
                loc.setLongitude(lng);
                loc.setAltitude(50.0);
                loc.setAccuracy(3.0f);
                loc.setSpeed(0.0f);
                loc.setBearing(0.0f);
                loc.setTime(System.currentTimeMillis());
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                    loc.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
                }
                locationManager.setTestProviderLocation(p, loc);
            } catch (Exception ignored) {
            }
        }
    }

    private Notification buildNotification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(
                this,
                0,
                openIntent,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0
        );

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        return builder
                .setContentTitle("بث موقع وهمي: " + currentName)
                .setContentText(currentLat + ", " + currentLng)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "خدمة بث الموقع الوهمي",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onDestroy() {
        if (handler != null && mockRunnable != null) {
            handler.removeCallbacks(mockRunnable);
        }
        if (locationManager != null) {
            String[] providers = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER};
            for (String p : providers) {
                try {
                    locationManager.setTestProviderEnabled(p, false);
                    locationManager.removeTestProvider(p);
                } catch (Exception ignored) {
                }
            }
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
