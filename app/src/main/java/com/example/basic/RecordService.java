package com.example.basic;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.DisplayMetrics;
import androidx.core.app.NotificationCompat;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class RecordService extends Service {
    public static final String ACTION_START = "START";
    public static final String ACTION_STOP = "STOP";
    public static final String EXTRA_RESULT_CODE = "code";
    public static final String EXTRA_DATA = "data";
    public static final String EXTRA_HEIGHT = "height";
    public static final String EXTRA_FPS = "fps";
    private static final String CHANNEL_ID = "rekam";

    private MediaProjection projection;
    private MediaRecorder recorder;
    private VirtualDisplay display;
    private ParcelFileDescriptor pfd;
    private FloatingButton floating;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;

        if (ACTION_STOP.equals(intent.getAction())) {
            stopRecording();
            stopSelf();
            return START_NOT_STICKY;
        }

        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(
                new NotificationChannel(CHANNEL_ID, "Rekam layar", NotificationManager.IMPORTANCE_LOW));

        Notification notif = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Sedang merekam layar")
                .setSmallIcon(android.R.drawable.presence_video_online)
                .setOngoing(true)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        } else {
            startForeground(1, notif);
        }

        int code = intent.getIntExtra(EXTRA_RESULT_CODE, 0);
        Intent data = intent.getParcelableExtra(EXTRA_DATA);
        int targetHeight = intent.getIntExtra(EXTRA_HEIGHT, 720);
        int fps = intent.getIntExtra(EXTRA_FPS, 30);
        try {
            startRecording(code, data, targetHeight, fps);
            if (Settings.canDrawOverlays(this)) {
                floating = new FloatingButton(this);
                floating.show();
            }
        } catch (Exception e) {
            stopRecording();
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private void startRecording(int code, Intent data, int targetHeight, int fps) throws IOException {
        MediaProjectionManager mpm = getSystemService(MediaProjectionManager.class);
        projection = mpm.getMediaProjection(code, data);
        projection.registerCallback(new MediaProjection.Callback() {}, null);

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int screenW = metrics.widthPixels;
        int screenH = metrics.heightPixels;

        // Tinggi sesuai pilihan, lebar mengikuti rasio layar
        int height = Math.min(targetHeight, Math.min(screenW, screenH));
        int width = (int) ((double) screenW / screenH * height);
        width &= ~1;
        height &= ~1;

        // Bitrate menyesuaikan resolusi dan FPS, minimal 1 Mbps
        int bitrate = Math.max(1_000_000, (int) (width * height * fps * 0.07));

        String name = "rekam_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".mp4";

        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, name);
        values.put(MediaStore.Downloads.MIME_TYPE, "video/mp4");
        values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Rekam");
        Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new IOException("Gagal membuat file di Download");
        pfd = getContentResolver().openFileDescriptor(uri, "w");

        if (Build.VERSION.SDK_INT >= 31) {
            recorder = new MediaRecorder(this);
        } else {
            recorder = new MediaRecorder();
        }
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
        recorder.setVideoSize(width, height);
        recorder.setVideoFrameRate(fps);
        recorder.setVideoEncodingBitRate(bitrate);
        recorder.setOutputFile(pfd.getFileDescriptor());
        recorder.prepare();

        display = projection.createVirtualDisplay("rekam", width, height, metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recorder.getSurface(), null, null);
        recorder.start();
    }

    private void stopRecording() {
        if (floating != null) {
            floating.hide();
            floating = null;
        }
        if (recorder != null) {
            try {
                recorder.stop();
            } catch (RuntimeException e) {
                // Rekaman terlalu singkat, file tetap ditutup di bawah
            }
            recorder.reset();
            recorder.release();
            recorder = null;
        }
        if (display != null) {
            display.release();
            display = null;
        }
        if (projection != null) {
            projection.stop();
            projection = null;
        }
        if (pfd != null) {
            try {
                pfd.close();
            } catch (IOException e) {
                // abaikan
            }
            pfd = null;
        }
    }

    @Override
    public void onDestroy() {
        stopRecording();
        super.onDestroy();
    }
}
