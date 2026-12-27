package com.example.basic;

import android.Manifest;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioGroup;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {
    private static final int REQ_CAPTURE = 1;
    private boolean recording = false;
    private Button button;
    private RadioGroup resGroup;
    private RadioGroup fpsGroup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        button = findViewById(R.id.recordButton);
        resGroup = findViewById(R.id.resGroup);
        fpsGroup = findViewById(R.id.fpsGroup);

        if (Build.VERSION.SDK_INT >= 33) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2);
        }

        button.setOnClickListener(v -> {
            if (recording) {
                Intent stop = new Intent(this, RecordService.class);
                stop.setAction(RecordService.ACTION_STOP);
                startService(stop);
                recording = false;
                button.setText("Mulai Rekam");
            } else {
                MediaProjectionManager mpm =
                        (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
                startActivityForResult(mpm.createScreenCaptureIntent(), REQ_CAPTURE);
            }
        });
    }

    private int selectedHeight() {
        int id = resGroup.getCheckedRadioButtonId();
        if (id == R.id.r144) return 144;
        if (id == R.id.r240) return 240;
        if (id == R.id.r360) return 360;
        if (id == R.id.r480) return 480;
        if (id == R.id.r1080) return 1080;
        if (id == R.id.r1440) return 1440;
        if (id == R.id.r2160) return 2160;
        return 720;
    }

    private int selectedFps() {
        int id = fpsGroup.getCheckedRadioButtonId();
        if (id == R.id.f24) return 24;
        if (id == R.id.f60) return 60;
        if (id == R.id.f90) return 90;
        if (id == R.id.f120) return 120;
        if (id == R.id.f144) return 144;
        if (id == R.id.f165) return 165;
        if (id == R.id.f240) return 240;
        return 30;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CAPTURE && resultCode == RESULT_OK) {
            Intent start = new Intent(this, RecordService.class);
            start.setAction(RecordService.ACTION_START);
            start.putExtra(RecordService.EXTRA_RESULT_CODE, resultCode);
            start.putExtra(RecordService.EXTRA_DATA, data);
            start.putExtra(RecordService.EXTRA_HEIGHT, selectedHeight());
            start.putExtra(RecordService.EXTRA_FPS, selectedFps());
            ContextCompat.startForegroundService(this, start);
            recording = true;
            button.setText("Stop Rekam");
        }
    }
}
