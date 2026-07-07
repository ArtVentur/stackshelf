package com.kw.zonestrobe;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

public class OverlayManager {
    public static final int PULSE_PERIOD_MS = 600;
    public static final int PULSE_COUNT = 3;
    public static final float PULSE_MIN_ALPHA = 0.25f;
    public static final float PULSE_MAX_ALPHA = 0.45f;
    public static final long HARD_TIMEOUT_MS = 60_000;

    private final Context context;
    private final WindowManager windowManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private View overlayView;
    private Runnable timeoutRunnable;

    public OverlayManager(Context context) {
        this.context = context.getApplicationContext();
        this.windowManager = (WindowManager) this.context.getSystemService(Context.WINDOW_SERVICE);
    }

    public void show(Verdict verdict) {
        remove();

        int color;
        boolean showBadge;
        switch (verdict) {
            case GREEN: color = Color.GREEN; showBadge = false; break;
            case YELLOW: color = Color.YELLOW; showBadge = false; break;
            case RED_UNCERTAIN: color = Color.RED; showBadge = true; break;
            default: color = Color.RED; showBadge = false; break;
        }

        FrameLayout layout = new FrameLayout(context);
        layout.setBackgroundColor(color);

        if (showBadge) {
            TextView badge = new TextView(context);
            badge.setText("?");
            badge.setTextColor(Color.WHITE);
            badge.setTextSize(32);
            FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            badgeParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            badgeParams.bottomMargin = 120;
            layout.addView(badge, badgeParams);
        }

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;

        windowManager.addView(layout, params);
        overlayView = layout;

        layout.setAlpha(PULSE_MIN_ALPHA);
        ValueAnimator pulse = ValueAnimator.ofFloat(PULSE_MIN_ALPHA, PULSE_MAX_ALPHA);
        pulse.setDuration(PULSE_PERIOD_MS / 2);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.setRepeatCount(PULSE_COUNT * 2 - 1);
        pulse.addUpdateListener(a -> layout.setAlpha((float) a.getAnimatedValue()));
        pulse.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                layout.setAlpha(PULSE_MAX_ALPHA);
            }
        });
        pulse.start();

        timeoutRunnable = this::remove;
        mainHandler.postDelayed(timeoutRunnable, HARD_TIMEOUT_MS);
    }

    public void remove() {
        if (overlayView != null) {
            try { windowManager.removeView(overlayView); } catch (Exception ignored) {}
            overlayView = null;
        }
        if (timeoutRunnable != null) {
            mainHandler.removeCallbacks(timeoutRunnable);
            timeoutRunnable = null;
        }
    }
}
