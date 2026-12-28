package com.example.basic;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;

public class FloatingButton {
    public static boolean stoppedByButton = false;

    private final Context context;
    private final WindowManager wm;
    private final Runnable onTap;
    private View view;
    private WindowManager.LayoutParams params;

    public FloatingButton(Context context, Runnable onTap) {
        this.context = context;
        this.wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        this.onTap = onTap;
    }

    public boolean isShowing() {
        return view != null;
    }

    // recordingNow: true = tampil kotak (berhenti), false = tampil lingkaran (mulai)
    public void show(boolean recordingNow) {
        if (view != null) return;

        float density = context.getResources().getDisplayMetrics().density;
        int size = (int) (37 * density);

        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.parseColor("#1B1F1A"));

        Drawable background;
        if (recordingNow) {
            GradientDrawable square = new GradientDrawable();
            square.setShape(GradientDrawable.RECTANGLE);
            square.setColor(Color.parseColor("#8CB31D"));
            square.setCornerRadius(3 * density);
            LayerDrawable layers = new LayerDrawable(new Drawable[]{circle, square});
            int inset = (int) (18 * density);
            layers.setLayerInset(1, inset, inset, inset, inset);
            background = layers;
        } else {
            background = circle;
        }

        Button button = new Button(context);
        button.setBackground(background);
        button.setText("");
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(size);
        button.setMinHeight(size);
        button.setMinimumWidth(size);
        button.setMinimumHeight(size);

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
                size,
                size,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 100;
        params.y = 300;

        final int[] start = new int[2];
        final float[] touch = new float[2];
        final boolean[] moved = new boolean[1];

        button.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    start[0] = params.x;
                    start[1] = params.y;
                    touch[0] = event.getRawX();
                    touch[1] = event.getRawY();
                    moved[0] = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = (int) (event.getRawX() - touch[0]);
                    int dy = (int) (event.getRawY() - touch[1]);
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) moved[0] = true;
                    params.x = start[0] + dx;
                    params.y = start[1] + dy;
                    wm.updateViewLayout(view, params);
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!moved[0] && onTap != null) {
                        onTap.run();
                    }
                    return true;
            }
            return false;
        });

        view = button;
        wm.addView(view, params);
    }

    public void hide() {
        if (view != null) {
            wm.removeView(view);
            view = null;
        }
    }
}
