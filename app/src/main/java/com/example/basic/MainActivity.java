package com.example.basic;

import android.Manifest;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import java.io.IOException;

public class MainActivity extends AppCompatActivity {
    private Button button;
    private Button overlayButton;
    private TextView titleText;
    private TextView infoText;
    private TextView githubLink;
    private TextView settingsButton;
    private View settingsPanel;
    private View mainContent;
    private ImageView bgImage;
    private TextureView bgVideo;
    private SeekBar blurSeek;
    private MediaPlayer player;

    private EditText colorText, colorButtonBg, colorButtonStroke,
            colorTitleBg, colorTitleStroke, colorInfoBg, colorInfoStroke;

    private final ActivityResultLauncher<String[]> pickImage =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
                Prefs.saveBg(this, uri.toString(), false);
                applyBackground();
            });

    private final ActivityResultLauncher<String[]> pickVideo =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
                Prefs.saveBg(this, uri.toString(), true);
                applyBackground();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Layar penuh: sembunyikan bar atas dan bawah
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat insets =
                new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        insets.hide(WindowInsetsCompat.Type.systemBars());
        insets.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);

        setContentView(R.layout.activity_main);

        button = findViewById(R.id.recordButton);
        overlayButton = findViewById(R.id.overlayButton);
        titleText = findViewById(R.id.titleText);
        infoText = findViewById(R.id.infoText);
        githubLink = findViewById(R.id.githubLink);
        settingsButton = findViewById(R.id.settingsButton);
        settingsPanel = findViewById(R.id.settingsPanel);
        mainContent = findViewById(R.id.mainContent);
        bgImage = findViewById(R.id.bgImage);
        bgVideo = findViewById(R.id.bgVideo);
        blurSeek = findViewById(R.id.blurSeek);

        colorText = findViewById(R.id.colorText);
        colorButtonBg = findViewById(R.id.colorButtonBg);
        colorButtonStroke = findViewById(R.id.colorButtonStroke);
        colorTitleBg = findViewById(R.id.colorTitleBg);
        colorTitleStroke = findViewById(R.id.colorTitleStroke);
        colorInfoBg = findViewById(R.id.colorInfoBg);
        colorInfoStroke = findViewById(R.id.colorInfoStroke);

        if (Build.VERSION.SDK_INT >= 33) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2);
        }

        // Tombol on/off melayang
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

        // Menu pengaturan
        settingsButton.setOnClickListener(v -> openSettings());
        findViewById(R.id.btnClosePanel).setOnClickListener(v -> closeSettings());
        findViewById(R.id.btnPickImage).setOnClickListener(v ->
                pickImage.launch(new String[]{"image/*"}));
        findViewById(R.id.btnPickVideo).setOnClickListener(v ->
                pickVideo.launch(new String[]{"video/*"}));
        findViewById(R.id.btnClearBg).setOnClickListener(v -> {
            Prefs.clearBg(this);
            applyBackground();
        });

        blurSeek.setProgress(Prefs.blur(this));
        blurSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (fromUser) {
                    Prefs.saveBlur(MainActivity.this, p);
                    applyBlur();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });

        loadColorFields();
        findViewById(R.id.btnSaveColors).setOnClickListener(v -> saveColors());

        bgVideo.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override public void onSurfaceTextureAvailable(android.graphics.SurfaceTexture s, int w, int h) {
                startVideo(new Surface(s));
            }
            @Override public void onSurfaceTextureSizeChanged(android.graphics.SurfaceTexture s, int w, int h) {}
            @Override public boolean onSurfaceTextureDestroyed(android.graphics.SurfaceTexture s) {
                releasePlayer();
                return true;
            }
            @Override public void onSurfaceTextureUpdated(android.graphics.SurfaceTexture s) {}
        });

        applyBackground();
        applyColors();
        applyBlur();
    }

    private void openSettings() {
        settingsPanel.setVisibility(View.VISIBLE);
        mainContent.setVisibility(View.GONE);
        settingsButton.setVisibility(View.GONE);
    }

    private void closeSettings() {
        settingsPanel.setVisibility(View.GONE);
        mainContent.setVisibility(View.VISIBLE);
        settingsButton.setVisibility(View.VISIBLE);
    }

    private void applyBackground() {
        releasePlayer();
        bgImage.setVisibility(View.GONE);
        bgVideo.setVisibility(View.GONE);

        String uri = Prefs.bgUri(this);
        if (uri == null) {
            applyBlur();
            return;
        }
        if (Prefs.bgIsVideo(this)) {
            bgVideo.setVisibility(View.VISIBLE);
            // Video dimulai dari onSurfaceTextureAvailable
            if (bgVideo.isAvailable()) {
                startVideo(new Surface(bgVideo.getSurfaceTexture()));
            }
        } else {
            bgImage.setVisibility(View.VISIBLE);
            try {
                bgImage.setImageURI(Uri.parse(uri));
            } catch (Exception e) {
                Toast.makeText(this, "Gagal memuat foto", Toast.LENGTH_SHORT).show();
            }
        }
        applyBlur();
    }

    private void startVideo(Surface surface) {
        String uri = Prefs.bgUri(this);
        if (uri == null || !Prefs.bgIsVideo(this)) return;
        try {
            player = new MediaPlayer();
            player.setDataSource(this, Uri.parse(uri));
            player.setSurface(surface);
            player.setLooping(true);
            player.setVolume(0f, 0f);
            player.prepareAsync();
            player.setOnPreparedListener(MediaPlayer::start);
        } catch (IOException | IllegalArgumentException | SecurityException e) {
            Toast.makeText(this, "Gagal memuat video", Toast.LENGTH_SHORT).show();
        }
    }

    private void releasePlayer() {
        if (player != null) {
            try {
                player.stop();
            } catch (IllegalStateException ignored) {}
            player.release();
            player = null;
        }
    }

    // Blur hanya bisa di Android 12 ke atas
    private void applyBlur() {
        int radius = Prefs.blur(this);
        if (Build.VERSION.SDK_INT >= 31) {
            float r = radius * 1.0f;
            bgImage.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(r, r,
                    android.graphics.Shader.TileMode.CLAMP));
            bgVideo.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(r, r,
                    android.graphics.Shader.TileMode.CLAMP));
        }
    }

    private void loadColorFields() {
        colorText.setText(Prefs.color(this, Prefs.KEY_TEXT, Prefs.DEF_TEXT) == 0 ? "" :
                hexOf(Prefs.color(this, Prefs.KEY_TEXT, Prefs.DEF_TEXT)));
        colorButtonBg.setText(hexOf(Prefs.color(this, Prefs.KEY_BUTTON_BG, Prefs.DEF_BUTTON_BG)));
        colorButtonStroke.setText(hexOf(Prefs.color(this, Prefs.KEY_BUTTON_STROKE, Prefs.DEF_BUTTON_STROKE)));
        colorTitleBg.setText(hexOf(Prefs.color(this, Prefs.KEY_TITLE_BG, Prefs.DEF_TITLE_BG)));
        colorTitleStroke.setText(hexOf(Prefs.color(this, Prefs.KEY_TITLE_STROKE, Prefs.DEF_TITLE_STROKE)));
        colorInfoBg.setText(hexOf(Prefs.color(this, Prefs.KEY_INFO_BG, Prefs.DEF_INFO_BG)));
        colorInfoStroke.setText(hexOf(Prefs.color(this, Prefs.KEY_INFO_STROKE, Prefs.DEF_INFO_STROKE)));
    }

    private static String hexOf(int color) {
        return String.format("%06X", (0xFFFFFF & color));
    }

    private void saveColors() {
        boolean ok = Prefs.saveColor(this, Prefs.KEY_TEXT, colorText.getText().toString())
                & Prefs.saveColor(this, Prefs.KEY_BUTTON_BG, colorButtonBg.getText().toString())
                & Prefs.saveColor(this, Prefs.KEY_BUTTON_STROKE, colorButtonStroke.getText().toString())
                & Prefs.saveColor(this, Prefs.KEY_TITLE_BG, colorTitleBg.getText().toString())
                & Prefs.saveColor(this, Prefs.KEY_TITLE_STROKE, colorTitleStroke.getText().toString())
                & Prefs.saveColor(this, Prefs.KEY_INFO_BG, colorInfoBg.getText().toString())
                & Prefs.saveColor(this, Prefs.KEY_INFO_STROKE, colorInfoStroke.getText().toString());
        if (!ok) {
            Toast.makeText(this, "Ada kode warna yang salah, pakai 6 karakter, contoh 8CB31D",
                    Toast.LENGTH_LONG).show();
            return;
        }
        applyColors();
        Toast.makeText(this, "Warna disimpan", Toast.LENGTH_SHORT).show();
    }

    // Menerapkan warna dari pengaturan ke semua kotak dan tulisan
    private void applyColors() {
        int text = Prefs.color(this, Prefs.KEY_TEXT, Prefs.DEF_TEXT);
        titleText.setTextColor(text);
        infoText.setTextColor(text);
        githubLink.setTextColor(text);
        settingsButton.setTextColor(text);
        button.setTextColor(text);
        overlayButton.setTextColor(text);

        overlayButton.setBackground(box(
                Prefs.color(this, Prefs.KEY_BUTTON_BG, Prefs.DEF_BUTTON_BG),
                Prefs.color(this, Prefs.KEY_BUTTON_STROKE, Prefs.DEF_BUTTON_STROKE), 24, 3));
        button.setBackground(box(
                Prefs.color(this, Prefs.KEY_BUTTON_BG, Prefs.DEF_BUTTON_BG),
                Prefs.color(this, Prefs.KEY_BUTTON_STROKE, Prefs.DEF_BUTTON_STROKE), 24, 3));
        githubLink.setBackground(box(
                Prefs.color(this, Prefs.KEY_BUTTON_BG, Prefs.DEF_BUTTON_BG),
                Prefs.color(this, Prefs.KEY_BUTTON_STROKE, Prefs.DEF_BUTTON_STROKE), 24, 3));

        titleText.setBackground(box(
                Prefs.color(this, Prefs.KEY_TITLE_BG, Prefs.DEF_TITLE_BG),
                Prefs.color(this, Prefs.KEY_TITLE_STROKE, Prefs.DEF_TITLE_STROKE), 40, 4));

        infoText.setBackground(box(
                Prefs.color(this, Prefs.KEY_INFO_BG, Prefs.DEF_INFO_BG),
                Prefs.color(this, Prefs.KEY_INFO_STROKE, Prefs.DEF_INFO_STROKE), 24, 3));
    }

    private GradientDrawable box(int fill, int stroke, int radiusDp, int strokeDp) {
        float density = getResources().getDisplayMetrics().density;
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(radiusDp * density);
        d.setStroke((int) (strokeDp * density), stroke);
        return d;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (RecordState.isRecording) {
            button.setText("Stop Rekam");
        } else {
            button.setText("Mulai Rekam");
        }
        if (FloatingButton.stoppedByButton) {
            FloatingButton.stoppedByButton = false;
        }
        if (Prefs.bgIsVideo(this) && player == null && bgVideo.isAvailable()) {
            startVideo(new Surface(bgVideo.getSurfaceTexture()));
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (player != null && player.isPlaying()) {
            player.pause();
        }
    }

    @Override
    protected void onDestroy() {
        releasePlayer();
        super.onDestroy();
    }
}
