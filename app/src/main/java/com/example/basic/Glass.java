package com.example.basic;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;

public class Glass {
    // Membuat kotak kaca: tepi terang, isi transparan, dan kilau di bagian atas
    public static Drawable make(Context c, int fill, int stroke, int radiusDp, int strokeDp) {
        float d = c.getResources().getDisplayMetrics().density;
        float radius = radiusDp * d;
        int s = (int) (strokeDp * d);
        float inner = Math.max(0, radius - s);

        // Tepi: terang di kiri atas, lebih redup di kanan bawah
        GradientDrawable rim = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{argb(0xD0, 0xFFFFFF), argb(0x40, stroke), argb(0x70, 0xFFFFFF)});
        rim.setShape(GradientDrawable.RECTANGLE);
        rim.setCornerRadius(radius);

        // Isi kaca: transparan dengan sedikit warna dari pengaturan
        GradientDrawable body = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{argb(0x40, 0xFFFFFF), argb(0x18, fill), argb(0x30, fill)});
        body.setShape(GradientDrawable.RECTANGLE);
        body.setCornerRadius(inner);

        // Kilau di bagian atas, seperti pantulan cahaya pada kaca
        GradientDrawable shine = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{argb(0x80, 0xFFFFFF), argb(0x00, 0xFFFFFF)});
        shine.setShape(GradientDrawable.RECTANGLE);
        shine.setCornerRadius(inner);

        LayerDrawable layers = new LayerDrawable(new Drawable[]{rim, body, shine});
        layers.setLayerInset(1, s, s, s, s);
        layers.setLayerInset(2, s, s, s, s);
        return layers;
    }

    private static int argb(int alpha, int rgb) {
        return (alpha << 24) | (rgb & 0x00FFFFFF);
    }
}
