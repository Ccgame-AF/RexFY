package com.example.basic;

import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;

public class FloatingButton {
    private final Context context;
    private final WindowManager wm;
    private View view;

    public FloatingButton(Context context) {
        this.context = context;
        this.wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
    }

    public void show() {
        if (view != null) return;

        Button button = new Button(context);
        button.setText("Stop");
        button.setAllCaps(false);
        button.setOnClickListener(v -> {
            Intent stop = new Intent(context, RecordService.class);
            stop.setAction(RecordService.ACTION_STOP);
            context.startService(stop);
            hide();
        });
        view = button;

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.END;
        params.x = 20;
        params.y = 200;

        wm.addView(view, params);
    }

    public void hide() {
        if (view != null) {
            wm.removeView(view);
            view = null;
        }
    }
}
