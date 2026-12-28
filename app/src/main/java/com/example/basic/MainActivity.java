package com.example.basic;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class MainActivity extends AppCompatActivity {
    private Button button;
    private Button overlayButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Layar penuh: sembunyikan bar atas dan bar bawah
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat insets =
                new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        insets.hide(WindowInsetsCompat.Type.systemBars());
        insets.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);

        setContentView(R.layout.activity_main);
        button = findViewById(R.id.recordButton);
        overlayButton = findViewById(R.id.overlayButton);
        TextView githubLink = findViewById(R.id.githubLink);

        if (Build.VERSION.SDK_INT >= 33) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2);
        }

        // Tombol on/off: nyalakan atau matikan tombol melayang
        overlayButton.setOnClickListener(v -> {
            if (OverlayService.running) {
                Intent hide = new Intent(this, OverlayService.class);
                hide.setAction(OverlayService.ACTION_HIDE);
                startService(hide);
                return;
            }
            if (!Settings.canDrawOverlays(this)) {
                Intent perm = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(perm);
                return;
            }
            Intent show = new Intent(this, OverlayService.class);
            show.setAction(OverlayService.ACTION_SHOW);
            startForegroundService(show);
        });

        button.setOnClickListener(v -> {
            if (RecordState.isRecording) {
                Intent stop = new Intent(this, RecordService.class);
                stop.setAction(RecordService.ACTION_STOP);
                startService(stop);
            } else {
                Intent capture = new Intent(this, CaptureActivity.class);
                startActivity(capture);
            }
        });

        githubLink.setOnClickListener(v -> {
            Intent open = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/Ccgame-AF/RexFY/releases"));
            startActivity(open);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (RecordState.isRecording) {
            button.setText("Stop Rekam");
        } else {
            button.setText("Mulai Rekam");
        }
    }
}
