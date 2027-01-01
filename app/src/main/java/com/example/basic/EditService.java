package com.example.basic;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.MediaStore;
import androidx.core.app.NotificationCompat;
import androidx.media3.common.Effect;
import androidx.media3.common.MediaItem;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.effect.Presentation;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.Effects;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.ProgressHolder;
import androidx.media3.transformer.Transformer;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class EditService extends Service {
    public static final String ACTION_START = "EDIT_START";
    public static final String ACTION_CANCEL = "EDIT_CANCEL";
    public static final String EXTRA_HEIGHT = "height";
    // Tidak dipakai lagi, tetap ada agar kode lama di MainActivity bisa dikompilasi
    public static final String EXTRA_TOTAL = "total";

    private static final String CHANNEL = "edit";
    private static final int PROGRESS_ID = 2;
    private static final int DONE_ID = 3;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ProgressHolder holder = new ProgressHolder();
    private Transformer transformer;
    private String outPath = "";
    private boolean finished;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (finished || transformer == null) return;
            int state = transformer.getProgress(holder);
            if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                getSystemService(NotificationManager.class).notify(PROGRESS_ID, progress(holder.progress));
            }
            main.postDelayed(this, 500);
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;

        if (ACTION_CANCEL.equals(intent.getAction())) {
            cancel();
            return START_NOT_STICKY;
        }
        if (!ACTION_START.equals(intent.getAction()) || transformer != null) return START_NOT_STICKY;

        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(
                new NotificationChannel(CHANNEL, "Proses video", NotificationManager.IMPORTANCE_LOW));

        // Wajib memanggil startForeground dulu, walaupun nanti langsung gagal
        Notification first = progress(0);
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(PROGRESS_ID, first, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(PROGRESS_ID, first);
        }

        int height = intent.getIntExtra(EXTRA_HEIGHT, 1440);
        Uri input = latestRecording();
        if (input == null) {
            finish(false, "Belum ada rekaman di Download/Rekam");
            return START_NOT_STICKY;
        }
        start(input, height);
        return START_NOT_STICKY;
    }

    // Rekaman terbaru yang disimpan Rexfy di Download/Rekam
    private Uri latestRecording() {
        Uri collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
        String[] columns = {MediaStore.Downloads._ID};
        String where = MediaStore.Downloads.RELATIVE_PATH + " LIKE ? AND "
                + MediaStore.Downloads.DISPLAY_NAME + " LIKE ?";
        String[] args = {"Download/Rekam%", "rekam_%"};
        try (Cursor c = getContentResolver().query(collection, columns, where, args,
                MediaStore.Downloads.DATE_ADDED + " DESC")) {
            if (c != null && c.moveToFirst()) {
                return ContentUris.withAppendedId(collection, c.getLong(0));
            }
        }
        return null;
    }

    private void start(Uri input, int height) {
        File dir = getExternalFilesDir(Environment.DIRECTORY_MOVIES);
        if (dir == null) dir = getFilesDir();
        outPath = new File(dir, "hd_" + System.currentTimeMillis() + ".mp4").getAbsolutePath();

        // Tinggi tujuan (1440 = 2X dari 720p). Lebarnya mengikuti perbandingan layar.
        Presentation scale = Presentation.createForHeight(height);
        List<Effect> video = new ArrayList<>();
        video.add(scale);
        List<AudioProcessor> audio = new ArrayList<>();
        EditedMediaItem item = new EditedMediaItem.Builder(MediaItem.fromUri(input.toString()))
                .setEffects(new Effects(audio, video))
                .build();

        transformer = new Transformer.Builder(this)
                .addListener(new Transformer.Listener() {
                    @Override
                    public void onCompleted(Composition composition, ExportResult result) {
                        finish(true, outPath);
                    }

                    @Override
                    public void onError(Composition composition, ExportResult result, ExportException e) {
                        finish(false, "Gagal: " + e.getMessage());
                    }
                })
                .build();
        transformer.start(item, outPath);
        main.post(tick);
    }

    private void cancel() {
        if (finished) return;
        if (transformer != null) transformer.cancel();
        finish(false, "Dibatalkan");
    }

    private void finish(boolean ok, String message) {
        if (finished) return;
        finished = true;
        main.removeCallbacks(tick);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.notify(DONE_ID, doneNotification(ok, message));
        stopForeground(Service.STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private Notification progress(int percent) {
        Intent cancel = new Intent(this, EditService.class).setAction(ACTION_CANCEL);
        PendingIntent pi = PendingIntent.getService(this, 1, cancel, PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle("Memproses video (2X)")
                .setContentText(percent + "%")
                .setProgress(100, percent, false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(0, "Batal", pi)
                .build();
    }

    private Notification doneNotification(boolean ok, String message) {
        return new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(ok ? "Selesai" : "Tidak selesai")
                .setContentText(message)
                .setAutoCancel(true)
                .build();
    }
}
