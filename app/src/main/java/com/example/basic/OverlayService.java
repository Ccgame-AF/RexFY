package com.example.basic;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import androidx.core.app.NotificationCompat;

public class OverlayService extends Service {
    public static final String ACTION_SHOW = "SHOW";
    public static final String ACTION_HIDE = "HIDE";
    private static final String CHANNEL_ID = "overlay";

    // true selama tombol melayang sedang tampil, dipakai tombol on/off di aplikasi
    public static volatile boolean running = false;

    private FloatingButton floating;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;

        if (ACTION_HIDE.equals(intent.getAction())) {
            if (floating != null) floating.hide();
            running = false;
            stopSelf();
            return START_NOT_STICKY;
        }

        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(
                new NotificationChannel(CHANNEL_ID, "Tombol rekam", NotificationManager.IMPORTANCE_MIN));

        Notification notif = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Tombol rekam aktif")
                .setSmallIcon(android.R.drawable.presence_video_online)
                .setOngoing(true)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(2, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(2, notif);
        }

        if (!Settings.canDrawOverlays(this)) {
            running = false;
            stopSelf();
            return START_NOT_STICKY;
        }

        if (floating == null) {
            floating = new FloatingButton(this, this::onButtonTap);
        }
        // Gambar ulang tombol supaya sesuai status rekaman terbaru
        floating.hide();
        floating.show(RecordState.isRecording);
        running = true;
        return START_STICKY;
    }

    private void onButtonTap() {
        if (RecordState.isRecording) {
            // Berhenti merekam, lalu kembalikan tombol ke lingkaran
            Intent stop = new Intent(this, RecordService.class);
            stop.setAction(RecordService.ACTION_STOP);
            startService(stop);
            floating.hide();
            floating.show(false);
        } else {
            // Mulai merekam lewat layar transparan yang menampilkan pop-up izin
            Intent capture = new Intent(this, CaptureActivity.class);
            capture.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(capture);
        }
    }

    @Override
    public void onDestroy() {
        if (floating != null) floating.hide();
        running = false;
        super.onDestroy();
    }
}
