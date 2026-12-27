package com.example.basic;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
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
    private View view;
    private WindowManager.LayoutParams params;

    public FloatingButton(Context context) {
        this.context = context;
        this.wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
    }

    public void show() {
        if (view != null) return;

        float density = context.getResources().getDisplayMetrics().density;
        int size = (int) (56 * density);

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#2E9E5B"));

        Button button = new Button(context);
        button.setBackground(bg);
        button.setText("\u25A0");
        button.setTextColor(Color.WHITE);
        button.setTextSize(20);
        button.setAllCaps(false);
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
                    if (!moved[0]) {
                        stoppedByButton = true;
                        Intent stop = new Intent(context, RecordService.class);
                        stop.setAction(RecordService.ACTION_STOP);
                        context.startService(stop);
                        hide();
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
