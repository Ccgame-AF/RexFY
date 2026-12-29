package com.example.basic;

import android.Manifest;
import android.content.Intent;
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
    private SeekBar glassDepth, glassReflect, glassEdge, glassTint, glassBlur;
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
                if (uri == null) {
                    Toast.makeText(this, "Video tidak dipilih", Toast.LENGTH_LONG).show();
                    return;
                }
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception e) {
                    Toast.makeText(this, "Izin file gagal: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    return;
                }
                Prefs.saveBg(this, uri.toString(), true);
                Toast.makeText(this, "Video dipasang", Toast.LENGTH_SHORT).show();
                applyBackground();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setupCrashLog();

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

        glassDepth = findViewById(R.id.glassDepth);
        glassReflect = findViewById(R.id.glassReflect);
        glassEdge = findViewById(R.id.glassEdge);
        glassTint = findViewById(R.id.glassTint);
        glassBlur = findViewById(R.id.glassBlur);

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
            @Override public void onStopTrackingTouch(SeekBar s) {
                refreshGlass();
            }
        });

        setupGlassSliders();
        SeekBar disperseBar = findViewById(R.id.glassDisperse);
        disperseBar.setProgress(Prefs.glass(this, Prefs.KEY_GLASS_DISPERSE, Prefs.DEF_GLASS_DISPERSE));
        bindGlassSlider(disperseBar, Prefs.KEY_GLASS_DISPERSE);
        bounce(overlayButton);
        bounce(githubLink);
        bounce(settingsButton);
        View dock = findViewById(R.id.dock);
        dock.setTranslationY(300f);
        dock.animate().translationY(0f).setDuration(600)
                .setInterpolator(new android.view.animation.OvershootInterpolator())
                .withEndAction(this::refreshGlass);

        loadColorFields();
        findViewById(R.id.btnSaveColors).setOnClickListener(v -> saveColors());

        bgVideo.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override public void onSurfaceTextureAvailable(android.graphics.SurfaceTexture s, int w, int h) {
                startVideo(new Surface(s));
                refreshGlass();
            }
            @Override public void onSurfaceTextureSizeChanged(android.graphics.SurfaceTexture s, int w, int h) {}
            @Override public boolean onSurfaceTextureDestroyed(android.graphics.SurfaceTexture s) {
                releasePlayer();
                return true;
            }
            @Override public void onSurfaceTextureUpdated(android.graphics.SurfaceTexture s) {}
        });

        // Kaca perlu tahu ukuran latar, jadi diperbarui setiap latar selesai diukur
        View.OnLayoutChangeListener relayout = (v, l, t, r, b, ol, ot, or, ob) -> refreshGlass();
        bgImage.addOnLayoutChangeListener(relayout);
        bgVideo.addOnLayoutChangeListener(relayout);

        applyBackground();
        applyColors();
        applyBlur();
    }

    // Mencatat error saat crash, lalu menampilkannya waktu app dibuka lagi
    private void setupCrashLog() {
        final android.content.SharedPreferences log =
                getApplicationContext().getSharedPreferences("crash_log", MODE_PRIVATE);
        final String last = log.getString("error", null);
        if (last != null) {
            log.edit().remove("error").apply();
            Prefs.clearBg(this); // latar dilepas supaya app tidak crash berulang
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Error terakhir")
                    .setMessage(last)
                    .setPositiveButton("Salin", (d, w) -> {
                        android.content.ClipboardManager clip = (android.content.ClipboardManager)
                                getSystemService(CLIPBOARD_SERVICE);
                        clip.setPrimaryClip(android.content.ClipData.newPlainText("error", last));
                    })
                    .setNegativeButton("Tutup", null)
                    .show();
        }
        final Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
        if (old != null && old.getClass().getName().contains("MainActivity")) return;
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            String text = android.util.Log.getStackTraceString(error);
            if (text.length() > 4000) text = text.substring(0, 4000);
            log.edit().putString("error", text).commit();
            if (old != null) old.uncaughtException(thread, error);
        });
    }

    // Efek membal waktu tombol ditekan
    private void bounce(View view) {
        view.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == android.view.MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.85f).scaleY(0.85f).setDuration(100);
            } else if (a == android.view.MotionEvent.ACTION_UP
                    || a == android.view.MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(350)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(3f));
            }
            return false;
        });
    }

    // Menghubungkan lima slider kaca ke Prefs dan Glass
    private void setupGlassSliders() {
        glassDepth.setProgress(Prefs.glass(this, Prefs.KEY_GLASS_DEPTH, Prefs.DEF_GLASS_DEPTH));
        glassReflect.setProgress(Prefs.glass(this, Prefs.KEY_GLASS_REFLECT, Prefs.DEF_GLASS_REFLECT));
        glassEdge.setProgress(Prefs.glass(this, Prefs.KEY_GLASS_EDGE, Prefs.DEF_GLASS_EDGE));
        glassTint.setProgress(Prefs.glass(this, Prefs.KEY_GLASS_TINT, Prefs.DEF_GLASS_TINT));
        glassBlur.setProgress(Prefs.glass(this, Prefs.KEY_GLASS_BLUR, Prefs.DEF_GLASS_BLUR));

        bindGlassSlider(glassDepth, Prefs.KEY_GLASS_DEPTH);
        bindGlassSlider(glassReflect, Prefs.KEY_GLASS_REFLECT);
        bindGlassSlider(glassEdge, Prefs.KEY_GLASS_EDGE);
        bindGlassSlider(glassTint, Prefs.KEY_GLASS_TINT);
        bindGlassSlider(glassBlur, Prefs.KEY_GLASS_BLUR);
    }

    private void bindGlassSlider(SeekBar bar, String key) {
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (fromUser) {
                    Prefs.saveGlass(MainActivity.this, key, p);
                    Glass.loadSettings(MainActivity.this);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {
                refreshGlass();
            }
        });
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
            refreshGlass();
            return;
        }
        if (Prefs.bgIsVideo(this)) {
            bgVideo.setVisibility(View.VISIBLE);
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
        refreshGlass();
    }

    // Mengirim latar yang sekarang ke kotak kaca
    private void refreshGlass() {
        String uri = Prefs.bgUri(this);
        boolean video = Prefs.bgIsVideo(this);
        Glass.setSource(this, video ? bgVideo : bgImage, uri, video, Prefs.blur(this));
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

    // Blur latar (Android 12 ke atas)
    private void applyBlur() {
        int radius = Math.max(1, Prefs.blur(this));
        if (Build.VERSION.SDK_INT >= 31) {
            float r = radius * 1.0f;
            bgImage.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(r, r,
                    android.graphics.Shader.TileMode.CLAMP));
            bgVideo.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(r, r,
                    android.graphics.Shader.TileMode.CLAMP));
        }
    }

    private void loadColorFields() {
        colorText.setText(hexOf(Prefs.color(this, Prefs.KEY_TEXT, Prefs.DEF_TEXT)));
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

        int btnFill = Prefs.color(this, Prefs.KEY_BUTTON_BG, Prefs.DEF_BUTTON_BG);
        int btnStroke = Prefs.color(this, Prefs.KEY_BUTTON_STROKE, Prefs.DEF_BUTTON_STROKE);
        Glass.attach(overlayButton, btnFill, btnStroke, 24, 3);
        Glass.attach(button, btnFill, btnStroke, 24, 3);
        Glass.attach(githubLink, btnFill, btnStroke, 24, 3);
        Glass.attach(settingsButton, btnFill, btnStroke, 24, 3);
        Glass.attach(findViewById(R.id.dock), btnFill, btnStroke, 36, 2);

        Glass.attach(titleText,
                Prefs.color(this, Prefs.KEY_TITLE_BG, Prefs.DEF_TITLE_BG),
                Prefs.color(this, Prefs.KEY_TITLE_STROKE, Prefs.DEF_TITLE_STROKE), 40, 4);

        Glass.attach(infoText,
                Prefs.color(this, Prefs.KEY_INFO_BG, Prefs.DEF_INFO_BG),
                Prefs.color(this, Prefs.KEY_INFO_STROKE, Prefs.DEF_INFO_STROKE), 24, 3);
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
        Glass.loadSettings(this);
        refreshGlass();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Video latar tetap jalan walau app di belakang (saat rekam), jadi tidak di-pause
    }

    @Override
    protected void onDestroy() {
        releasePlayer();
        super.onDestroy();
    }
}
