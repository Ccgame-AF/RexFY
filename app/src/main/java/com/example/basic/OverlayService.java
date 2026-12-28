package com.example.basic;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import androidx.core.app.NotificationCompat;
import java.util.Locale;

public class OverlayService extends Service {
    public static final String ACTION_SHOW = "SHOW";
    public static final String ACTION_HIDE = "HIDE";
    private static final String CHANNEL_ID = "overlay";

    // true selama tombol melayang sedang tampil, dipakai tombol on/off di aplikasi
    public static volatile boolean running = false;

    private FloatingButton floating;
    private final Handler handler = new Handler(Looper.getMainLooper());

    // Dijalankan tiap detik untuk memperbarui tulisan waktu di tombol
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (floating == null || !floating.isShowing()) return;

            if (RecordState.isRecording) {
                if (RecordState.startTimeMs == 0) {
                    RecordState.startTimeMs = SystemClock.elapsedRealtime();
                }
                long sec = (SystemClock.elapsedRealtime() - RecordState.startTimeMs) / 1000;
                floating.setTimerText(String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60));
            } else {
                RecordState.startTimeMs = 0;
                floating.setTimerText("");
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;

        if (ACTION_HIDE.equals(intent.getAction())) {
            handler.removeCallbacks(tick);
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

        handler.removeCallbacks(tick);
        handler.post(tick);
        return START_STICKY;
    }

    private void onButtonTap() {
        if (RecordState.isRecording) {
            // Berhenti merekam, lalu kembalikan tombol ke lingkaran kosong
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
        handler.removeCallbacks(tick);
        if (floating != null) floating.hide();
        running = false;
        super.onDestroy();
    }
}
