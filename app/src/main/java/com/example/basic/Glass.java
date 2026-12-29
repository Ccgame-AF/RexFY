package com.example.basic;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.TextureView;
import android.view.View;
import androidx.annotation.RequiresApi;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Glass {
    // Shader kaca: tepi membias, interior sedikit gelap, pantulan terang di kiri atas
    private static final String SKSL =
            "uniform shader background;\n" +
            "uniform float2 size;\n" +
            "uniform float depth;\n" +
            "uniform float shine;\n" +
            "uniform float edge;\n" +
            "uniform float radius;\n" +
            "uniform float disperse;\n" +
            "uniform float4 tint;\n" +
            "float box(float2 p, float2 b, float r) {\n" +
            "  float2 q = abs(p) - b + r;\n" +
            "  return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;\n" +
            "}\n" +
            "half4 main(float2 coord) {\n" +
            "  float2 b = size * 0.5;\n" +
            "  float2 p = coord - b;\n" +
            "  float r = min(radius, min(b.x, b.y));\n" +
            "  float band = max(1.0, edge * min(size.x, size.y) * 2.0);\n" +
            "  float rim = clamp(1.0 + box(p, b, r) / band, 0.0, 1.0);\n" +
            "  float2 n = float2(box(p + float2(1.0, 0.0), b, r) - box(p - float2(1.0, 0.0), b, r),\n" +
            "                    box(p + float2(0.0, 1.0), b, r) - box(p - float2(0.0, 1.0), b, r));\n" +
            "  n = normalize(n + float2(0.0001));\n" +
            "  float2 bend = -n * rim * rim * depth * 12.0 * band;\n" +
            "  float3 rgb = float3(background.eval(coord + bend * (1.0 + disperse)).r,\n" +
            "                      background.eval(coord + bend).g,\n" +
            "                      background.eval(coord + bend * (1.0 - disperse)).b);\n" +
            "  rgb *= 0.78;\n" +
            "  rgb = mix(rgb, tint.rgb, tint.a);\n" +
            "  float lit = dot(n, float2(-0.7, -0.7));\n" +
            "  float rimPow = rim * rim * rim;\n" +
            "  rgb += rimPow * max(lit, 0.0) * shine * 0.9;\n" +
            "  rgb -= rimPow * max(-lit, 0.0) * 0.35;\n" +
            "  return half4(half3(clamp(rgb, 0.0, 1.0)), 1.0);\n" +
            "}\n";

    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static final List<View> hosts = new ArrayList<>();

    private static View source;
    private static boolean sourceIsVideo;
    private static String sourceUri;
    private static int sourceBlur;
    private static Bitmap frame;
    private static Context appCtx;

    // Pengaturan kaca, diisi dari Prefs
    private static float depth = 0.06f;
    private static float reflect = 0.5f;
    private static float edge = 0.2f;
    private static float tintAmount = 0.0f;
    private static int glassBlur = 4;
    private static float disperse = 0.2f;

    // Mengambil gambar video tiap 50 ms (20 kali sedetik) untuk latar kaca
    private static final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!sourceIsVideo || !(source instanceof TextureView)) return;
            TextureView tv = (TextureView) source;
            if (tv.isAvailable()) {
                Bitmap b = tv.getBitmap(frameW(), frameH());
                if (b != null) {
                    frame = b;
                    invalidateHosts();
                }
            }
            handler.postDelayed(this, 50);
        }
    };

    // Membaca nilai pengaturan (0 sampai 100) dan mengubahnya ke skala shader
    public static void loadSettings(Context c) {
        depth = Prefs.glass(c, Prefs.KEY_GLASS_DEPTH, Prefs.DEF_GLASS_DEPTH) / 1000f;
        reflect = Prefs.glass(c, Prefs.KEY_GLASS_REFLECT, Prefs.DEF_GLASS_REFLECT) / 100f;
        edge = 0.05f + Prefs.glass(c, Prefs.KEY_GLASS_EDGE, Prefs.DEF_GLASS_EDGE) / 500f;
        tintAmount = Prefs.glass(c, Prefs.KEY_GLASS_TINT, Prefs.DEF_GLASS_TINT) / 100f;
        glassBlur = Prefs.glass(c, Prefs.KEY_GLASS_BLUR, Prefs.DEF_GLASS_BLUR);
        disperse = Prefs.glass(c, Prefs.KEY_GLASS_DISPERSE, Prefs.DEF_GLASS_DISPERSE) / 200f;
        invalidateHosts();
    }

    // Memasang efek kaca ke sebuah kotak (TextView atau Button)
    public static void attach(View host, int fill, int stroke, int radiusDp, int strokeDp) {
        float density = host.getResources().getDisplayMetrics().density;
        if (!hosts.contains(host)) hosts.add(host);
        host.setBackground(new GlassDrawable(host, fill, stroke,
                radiusDp * density, strokeDp * density * 0.5f));
    }

    // Dipanggil saat latar, blur, atau ukuran layar berubah
    public static void setSource(Context c, View bg, String uri, boolean isVideo, int blur) {
        appCtx = c.getApplicationContext();
        source = bg;
        sourceUri = uri;
        sourceIsVideo = isVideo;
        sourceBlur = blur;
        handler.removeCallbacks(tick);
        frame = null;

        if (bg == null || bg.getWidth() == 0 || uri == null) {
            invalidateHosts();
            return;
        }

        if (isVideo) {
            handler.post(tick);
        } else {
            try {
                frame = loadImageFrame(appCtx, Uri.parse(uri), frameW(), frameH());
            } catch (IOException | RuntimeException e) {
                frame = null;
            }
        }
        invalidateHosts();
    }

    // Skala latar untuk blur kaca: makin besar nilai, makin kecil gambarnya, lalu diperbesar lagi
    private static float scale() {
        return 1f / (1f + glassBlur * 0.12f);
    }

    private static int frameW() {
        if (source == null) return 8;
        return Math.max(8, Math.round(source.getWidth() * scale()));
    }

    private static int frameH() {
        if (source == null) return 8;
        return Math.max(8, Math.round(source.getHeight() * scale()));
    }

    private static Bitmap loadImageFrame(Context c, Uri uri, int fw, int fh) throws IOException {
        ImageDecoder.Source src = ImageDecoder.createSource(c.getContentResolver(), uri);
        Bitmap raw = ImageDecoder.decodeBitmap(src, (decoder, info, src2) -> {
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            int w = info.getSize().getWidth();
            int h = info.getSize().getHeight();
            int max = Math.max(fw, fh) * 2;
            float k = Math.min(1f, (float) max / Math.max(w, h));
            decoder.setTargetSize(Math.max(1, Math.round(w * k)), Math.max(1, Math.round(h * k)));
        });

        // Gambar dipotong di tengah (centerCrop) sesuai ukuran latar
        Bitmap out = Bitmap.createBitmap(fw, fh, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        float sc = Math.max(fw / (float) raw.getWidth(), fh / (float) raw.getHeight());
        Matrix m = new Matrix();
        m.setScale(sc, sc);
        m.postTranslate((fw - raw.getWidth() * sc) / 2f, (fh - raw.getHeight() * sc) / 2f);
        cv.drawBitmap(raw, m, new Paint(Paint.FILTER_BITMAP_FLAG));
        raw.recycle();
        return out;
    }

    private static void invalidateHosts() {
        for (View v : hosts) v.invalidate();
    }

    // Gambar kotak kaca: membaca latar di posisi kotak, lalu dibelokkan lewat shader
    static class GlassDrawable extends Drawable {
        private final View host;
        private final int fill;
        private final int stroke;
        private final float radius;
        private final float strokePx;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();
        private final int[] hostPos = new int[2];
        private final int[] bgPos = new int[2];

        GlassDrawable(View host, int fill, int stroke, float radius, float strokePx) {
            this.host = host;
            this.fill = fill;
            this.stroke = stroke;
            this.radius = radius;
            this.strokePx = strokePx;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            float half = strokePx / 2f;
            rect.set(bounds.left + half, bounds.top + half, bounds.right - half, bounds.bottom - half);
            path.reset();
            path.addRoundRect(rect, radius, radius, Path.Direction.CW);

            // 1. Isi kotak: latar yang dibelokkan, atau warna gelap kalau tidak didukung
            if (Build.VERSION.SDK_INT >= 33 && frame != null && source != null) {
                drawRefracted(canvas, bounds.width(), bounds.height());
            } else {
                fillPaint.setStyle(Paint.Style.FILL);
                fillPaint.setShader(null);
                fillPaint.setColor(withAlpha(0x66, fill));
                canvas.drawPath(path, fillPaint);
            }

            // 2. Garis tepi tipis dengan warna kotak
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(strokePx);
            strokePaint.setColor(withAlpha(0xBB, stroke));
            canvas.drawPath(path, strokePaint);
        }

        @RequiresApi(33)
        private void drawRefracted(Canvas canvas, int w, int h) {
            host.getLocationInWindow(hostPos);
            source.getLocationInWindow(bgPos);
            float ox = hostPos[0] - bgPos[0];
            float oy = hostPos[1] - bgPos[1];
            float s = scale();

            Matrix m = new Matrix();
            m.setScale(1f / s, 1f / s);
            m.postTranslate(-ox, -oy);

            BitmapShader bs = new BitmapShader(frame, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            bs.setLocalMatrix(m);

            RuntimeShader rs = new RuntimeShader(SKSL);
            rs.setInputShader("background", bs);
            rs.setFloatUniform("size", (float) w, (float) h);
            rs.setFloatUniform("depth", depth);
            rs.setFloatUniform("shine", reflect);
            rs.setFloatUniform("edge", edge);
            rs.setFloatUniform("radius", radius);
            rs.setFloatUniform("disperse", disperse);
            rs.setFloatUniform("tint",
                    Color.red(fill) / 255f,
                    Color.green(fill) / 255f,
                    Color.blue(fill) / 255f,
                    tintAmount);

            fillPaint.setStyle(Paint.Style.FILL);
            fillPaint.setShader(rs);
            canvas.drawPath(path, fillPaint);
            fillPaint.setShader(null);
        }

        @Override
        public void setAlpha(int alpha) {}

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {}

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    private static int withAlpha(int alpha, int rgb) {
        return (alpha << 24) | (rgb & 0x00FFFFFF);
    }
}
