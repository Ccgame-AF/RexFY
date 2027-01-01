package com.example.basic;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import androidx.core.app.NotificationCompat;

public class EditService extends Service {
    public static final String ACTION_START = "EDIT_START";
    public static final String ACTION_CANCEL = "EDIT_CANCEL";
    public static final String EXTRA_TOTAL = "total";

    private static final String CHANNEL = "edit";
    private static final int PROGRESS_ID = 2;
    private static final int DONE_ID = 3;

    private volatile boolean cancelled;
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;

        if (ACTION_CANCEL.equals(intent.getAction())) {
            cancelled = true;
            return START_NOT_STICKY;
        }
        if (!ACTION_START.equals(intent.getAction())) return START_NOT_STICKY;

        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(
                new NotificationChannel(CHANNEL, "Proses video", NotificationManager.IMPORTANCE_LOW));

        int total = Math.max(1, intent.getIntExtra(EXTRA_TOTAL, 100));
        cancelled = false;

        Notification first = progress(0, total);
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(PROGRESS_ID, first, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(PROGRESS_ID, first);
        }

        new Thread(() -> run(total), "edit-worker").start();
        return START_NOT_STICKY;
    }

    private void run(int total) {
        for (int i = 0; i < total && !cancelled; i++) {
            // Langkah berikutnya: ganti bagian ini dengan proses video sungguhan
            try {
                Thread.sleep(50);
            } catch (InterruptedException ignored) {
                break;
            }
            getSystemService(NotificationManager.class).notify(PROGRESS_ID, progress(i + 1, total));
        }

        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.notify(DONE_ID, done(cancelled));
        stopForeground(Service.STOP_FOREGROUND_REMOVE);
        main.post(this::stopSelf);
    }

    private Notification progress(int done, int total) {
        Intent cancel = new Intent(this, EditService.class).setAction(ACTION_CANCEL);
        PendingIntent pi = PendingIntent.getService(this, 1, cancel, PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle("Memproses video")
                .setContentText(done + " / " + total)
                .setProgress(total, done, false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(0, "Batal", pi)
                .build();
    }

    private Notification done(boolean wasCancelled) {
        return new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(wasCancelled ? "Dibatalkan" : "Selesai")
                .setAutoCancel(true)
                .build();
    }
}
