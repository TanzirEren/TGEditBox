package com.tg.edit.box.jxs;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Friendly login mascot: eyes follow what you type, covers its eyes for secrets, blinks, shakes on errors. */
public class MascotView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();
    private final Path mouth = new Path();
    private final Handler h = new Handler(Looper.getMainLooper());
    private final int c1, c2;
    private final float d;
    private float look, cover, blink, bob, shake, joy;
    private ValueAnimator idle, lookAnim, coverAnim;
    private final Runnable blinker = new Runnable() {
        @Override public void run() {
            ValueAnimator b = ValueAnimator.ofFloat(0f, 1f, 0f);
            b.setDuration(170);
            b.addUpdateListener(a -> { blink = (float) a.getAnimatedValue(); invalidate(); });
            b.start();
            h.postDelayed(this, 2200 + (long) (Math.random() * 2600));
        }
    };

    public MascotView(Context c) { this(c, null); }
    public MascotView(Context c, AttributeSet a) {
        super(c, a);
        d = c.getResources().getDisplayMetrics().density;
        c1 = UI.attr(c, R.attr.appAccent);
        c2 = UI.attr(c, R.attr.appAccentDark);
    }

    public void setLook(float target) {
        target = Math.max(-1f, Math.min(1f, target));
        if (lookAnim != null) lookAnim.cancel();
        lookAnim = ValueAnimator.ofFloat(look, target);
        lookAnim.setDuration(200);
        lookAnim.addUpdateListener(a -> { look = (float) a.getAnimatedValue(); invalidate(); });
        lookAnim.start();
    }
    public void setCover(boolean on) {
        if (coverAnim != null) coverAnim.cancel();
        coverAnim = ValueAnimator.ofFloat(cover, on ? 1f : 0f);
        coverAnim.setDuration(260);
        coverAnim.setInterpolator(new DecelerateInterpolator());
        coverAnim.addUpdateListener(a -> { cover = (float) a.getAnimatedValue(); invalidate(); });
        coverAnim.start();
    }
    public void shake() {
        ValueAnimator s = ValueAnimator.ofFloat(0f, 1f);
        s.setDuration(480);
        s.addUpdateListener(a -> {
            float v = (float) a.getAnimatedValue();
            shake = (float) Math.sin(v * Math.PI * 7) * (1f - v) * 7f * d;
            invalidate();
        });
        s.start();
    }
    public void celebrate() {
        ValueAnimator j = ValueAnimator.ofFloat(0f, 1f, 0f);
        j.setDuration(900);
        j.addUpdateListener(a -> { joy = (float) a.getAnimatedValue(); invalidate(); });
        j.start();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        idle = ValueAnimator.ofFloat(0f, (float) (2 * Math.PI));
        idle.setDuration(2800); idle.setRepeatCount(ValueAnimator.INFINITE);
        idle.setInterpolator(new android.view.animation.LinearInterpolator());
        idle.addUpdateListener(a -> { bob = (float) Math.sin((float) a.getAnimatedValue()); invalidate(); });
        idle.start();
        h.postDelayed(blinker, 1500);
    }
    @Override protected void onDetachedFromWindow() {
        if (idle != null) idle.cancel();
        h.removeCallbacks(blinker);
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f + shake, cy = getHeight() / 2f + bob * 3f * d;
        c.save();
        c.rotate(shake * 0.35f / d, cx, cy);
        // ground shadow
        p.setShader(null); p.setStyle(Paint.Style.FILL);
        p.setColor(0x33000000);
        rf.set(cx - 44 * d, cy + 58 * d - bob * d, cx + 44 * d, cy + 66 * d - bob * d);
        c.drawOval(rf, p);
        // ears
        p.setColor(c2);
        c.drawCircle(cx - 46 * d, cy - 40 * d, 16 * d, p);
        c.drawCircle(cx + 46 * d, cy - 40 * d, 16 * d, p);
        p.setColor(0x66FFFFFF);
        c.drawCircle(cx - 46 * d, cy - 40 * d, 8 * d, p);
        c.drawCircle(cx + 46 * d, cy - 40 * d, 8 * d, p);
        // head
        p.setShader(new LinearGradient(cx, cy - 50 * d, cx, cy + 52 * d, c1, c2, Shader.TileMode.CLAMP));
        rf.set(cx - 60 * d, cy - 50 * d, cx + 60 * d, cy + 52 * d);
        c.drawRoundRect(rf, 46 * d, 46 * d, p);
        p.setShader(null);
        p.setColor(0x30FFFFFF);
        rf.set(cx - 50 * d, cy - 44 * d, cx + 8 * d, cy - 16 * d);
        c.drawRoundRect(rf, 14 * d, 14 * d, p);
        // dark visor
        p.setColor(0xE61A1C24);
        rf.set(cx - 46 * d, cy - 26 * d, cx + 46 * d, cy + 22 * d);
        c.drawRoundRect(rf, 24 * d, 24 * d, p);
        // eyes
        float ey = cy - 5 * d, er = 11 * d, open = 1f - 0.92f * blink;
        for (int i = -1; i <= 1; i += 2) {
            float ex = cx + i * 22 * d;
            p.setColor(0xFFFFFFFF);
            rf.set(ex - er, ey - er * open, ex + er, ey + er * open);
            c.drawOval(rf, p);
            if (open > 0.4f) {
                p.setColor(0xFF12141C);
                c.drawCircle(ex + look * 4.5f * d, ey + (cover > 0.5f ? 0 : 1) * d, 5.2f * d * Math.min(1f, open + 0.2f), p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(ex + look * 4.5f * d + 1.8f * d, ey - 1.6f * d, 1.5f * d, p);
            }
        }
        // cheeks
        p.setColor(0x55FF8FA3);
        c.drawCircle(cx - 38 * d, cy + 12 * d, 6 * d, p);
        c.drawCircle(cx + 38 * d, cy + 12 * d, 6 * d, p);
        // mouth
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.4f * d); p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFFFFFFFF);
        mouth.reset();
        mouth.moveTo(cx - 9 * d, cy + 12 * d);
        mouth.quadTo(cx, cy + 12 * d + (5 + 9 * joy) * d, cx + 9 * d, cy + 12 * d);
        c.drawPath(mouth, p);
        p.setStyle(Paint.Style.FILL);
        // hands: rest at the bottom, rise to cover the eyes
        for (int i = -1; i <= 1; i += 2) {
            float rx = cx + i * 56 * d, ry = cy + 56 * d;
            float tx = cx + i * 22 * d, ty = ey;
            float hx = rx + (tx - rx) * cover, hy = ry + (ty - ry) * cover - 4 * d * (float) Math.sin(cover * Math.PI);
            p.setColor(c2);
            c.drawCircle(hx, hy, 17 * d, p);
            p.setColor(0x55FFFFFF);
            c.drawCircle(hx - 4 * d, hy - 5 * d, 6 * d, p);
        }
        c.restore();
    }
}
