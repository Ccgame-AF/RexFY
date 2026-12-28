package com.example.basic;

import android.Manifest;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {
    private static final int REQ_CAPTURE = 1;
    private boolean recording = false;
    private Button button;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        button = findViewById(R.id.recordButton);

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

    @Override
    protected void onResume() {
        super.onResume();
        // Kalau rekaman dihentikan dari tombol melayang, ubah tampilan tombol di sini
        if (FloatingButton.stoppedByButton) {
            FloatingButton.stoppedByButton = false;
            recording = false;
            button.setText("Mulai Rekam");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CAPTURE && resultCode == RESULT_OK) {
            Intent start = new Intent(this, RecordService.class);
            start.setAction(RecordService.ACTION_START);
            start.putExtra(RecordService.EXTRA_RESULT_CODE, resultCode);
            start.putExtra(RecordService.EXTRA_DATA, data);
            ContextCompat.startForegroundService(this, start);
            recording = true;
            button.setText("Stop Rekam");
        }
    }
}
