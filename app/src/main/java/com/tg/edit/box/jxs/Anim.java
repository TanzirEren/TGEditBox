package com.tg.edit.box.jxs;

import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
public class Anim {
    @SuppressWarnings("ClickableViewAccessibility")
    public static void press(final View v) {
        v.setOnTouchListener((x, e) -> {
            int a = e.getAction();
            if (a == MotionEvent.ACTION_DOWN) v.animate().scaleX(.94f).scaleY(.94f).setDuration(90).start();
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL)
                v.animate().scaleX(1f).scaleY(1f).setDuration(160).setInterpolator(new OvershootInterpolator()).start();
            return false;
        });
    }
    public static void popIn(View v, long delay) {
        float d = v.getResources().getDisplayMetrics().density;
        v.setAlpha(0f); v.setTranslationY(24 * d);
        v.animate().alpha(1f).translationY(0f).setStartDelay(delay).setDuration(320).setInterpolator(new DecelerateInterpolator()).start();
    }
    public static void bounce(View v) {
        v.setScaleX(.8f); v.setScaleY(.8f);
        v.animate().scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(new OvershootInterpolator(3f)).start();
    }
}
