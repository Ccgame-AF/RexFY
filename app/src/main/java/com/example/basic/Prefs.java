package com.example.basic;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

public class Prefs {
    private static final String NAME = "rexfy_prefs";

    public static final String KEY_BG_URI = "bg_uri";
    public static final String KEY_BG_IS_VIDEO = "bg_is_video";
    public static final String KEY_BLUR = "blur";

    public static final String KEY_TEXT = "color_text";
    public static final String KEY_BUTTON_BG = "color_button_bg";
    public static final String KEY_BUTTON_STROKE = "color_button_stroke";
    public static final String KEY_TITLE_BG = "color_title_bg";
    public static final String KEY_TITLE_STROKE = "color_title_stroke";
    public static final String KEY_INFO_BG = "color_info_bg";
    public static final String KEY_INFO_STROKE = "color_info_stroke";

    public static final String DEF_TEXT = "EEEEEE";
    public static final String DEF_BUTTON_BG = "2D3F0E";
    public static final String DEF_BUTTON_STROKE = "8CB31D";
    public static final String DEF_TITLE_BG = "0A0C09";
    public static final String DEF_TITLE_STROKE = "1B1F1A";
    public static final String DEF_INFO_BG = "0A0C09";
    public static final String DEF_INFO_STROKE = "1B1F1A";

    // Pengaturan liquid glass, nilai 0 sampai 100
    public static final String KEY_GLASS_DEPTH = "glass_depth";
    public static final String KEY_GLASS_REFLECT = "glass_reflect";
    public static final String KEY_GLASS_EDGE = "glass_edge";
    public static final String KEY_GLASS_TINT = "glass_tint";
    public static final String KEY_GLASS_BLUR = "glass_blur";

    public static final int DEF_GLASS_DEPTH = 60;
    public static final int DEF_GLASS_REFLECT = 50;
    public static final int DEF_GLASS_EDGE = 40;
    public static final int DEF_GLASS_TINT = 0;
    public static final int DEF_GLASS_BLUR = 4;
    public static final String KEY_GLASS_DISPERSE = "glass_disperse";
    public static final int DEF_GLASS_DISPERSE = 40;

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    // Mengambil warna dari kode seperti "8CB31D" atau "#8CB31D"
    public static int color(Context c, String key, String defHex) {
        String hex = sp(c).getString(key, defHex);
        Integer parsed = parseHex(hex);
        if (parsed == null) parsed = parseHex(defHex);
        return parsed;
    }

    // Menyimpan warna baru. Mengembalikan false kalau kodenya tidak valid.
    public static boolean saveColor(Context c, String key, String input) {
        Integer parsed = parseHex(input);
        if (parsed == null) return false;
        sp(c).edit().putString(key, input.trim().replace("#", "").toUpperCase()).apply();
        return true;
    }

    public static int blur(Context c) {
        return sp(c).getInt(KEY_BLUR, 12);
    }

    public static void saveBlur(Context c, int value) {
        sp(c).edit().putInt(KEY_BLUR, value).apply();
    }

    public static String bgUri(Context c) {
        return sp(c).getString(KEY_BG_URI, null);
    }

    public static boolean bgIsVideo(Context c) {
        return sp(c).getBoolean(KEY_BG_IS_VIDEO, false);
    }

    public static void saveBg(Context c, String uri, boolean isVideo) {
        sp(c).edit()
                .putString(KEY_BG_URI, uri)
                .putBoolean(KEY_BG_IS_VIDEO, isVideo)
                .apply();
    }

    public static void clearBg(Context c) {
        sp(c).edit().remove(KEY_BG_URI).remove(KEY_BG_IS_VIDEO).apply();
    }

    // Mengambil nilai pengaturan kaca (0 sampai 100)
    public static int glass(Context c, String key, int def) {
        return sp(c).getInt(key, def);
    }

    public static void saveGlass(Context c, String key, int value) {
        sp(c).edit().putInt(key, value).apply();
    }

    private static Integer parseHex(String input) {
        if (input == null) return null;
        String hex = input.trim().replace("#", "");
        if (!hex.matches("[0-9A-Fa-f]{6}")) return null;
        return Color.parseColor("#" + hex.toUpperCase());
    }
}
