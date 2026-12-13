package com.tg.edit.box.jxs;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Soft, slowly moving colour blobs behind the UI. The glass panels sit on top of this. */
public class AuroraView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int bg;
    private final int[] cols = new int[3];
    private final RadialGradient[] g = new RadialGradient[3];
    private final boolean animated;
    private ValueAnimator va;
    private float t, radius;

    public AuroraView(Context c) {
        super(c);
        bg = UI.attr(c, R.attr.appBg);
        int accent = UI.attr(c, R.attr.appAccent);
        float[] hsv = new float[3];
        Color.colorToHSV(accent, hsv);
        float[] h2 = hsv.clone(); h2[0] = (h2[0] + 45) % 360;
        float[] h3 = hsv.clone(); h3[0] = (h3[0] + 300) % 360; h3[2] = Math.min(1f, h3[2] * 0.9f);
        cols[0] = accent;
        cols[1] = Color.HSVToColor(h2);
        cols[2] = Color.HSVToColor(h3);
        animated = Prefs.bool("aurora", true);
    }

    private static int alpha(int c, int a) { return (c & 0x00FFFFFF) | (a << 24); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        radius = Math.max(w, h) * 0.8f;
        boolean light = Color.luminance(bg) > 0.6f;
        int a = light ? 0x70 : 0x5C;
        for (int i = 0; i < 3; i++)
            g[i] = new RadialGradient(0, 0, radius, new int[]{alpha(cols[i], a), alpha(cols[i], 0)}, null, Shader.TileMode.CLAMP);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!animated) return;
        va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(28000); va.setRepeatCount(ValueAnimator.INFINITE); va.setInterpolator(new LinearInterpolator());
        va.addUpdateListener(a -> { t = (float) a.getAnimatedValue(); invalidate(); });
        va.start();
    }
    @Override protected void onDetachedFromWindow() {
        if (va != null) { va.cancel(); va = null; }
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas c) {
        c.drawColor(bg);
        float w = getWidth(), h = getHeight();
        double a = t * 2 * Math.PI;
        orb(c, 0, w * (0.18f + 0.22f * (float) Math.sin(a)), h * (0.12f + 0.10f * (float) Math.cos(a)), 1f);
        orb(c, 1, w * (0.86f - 0.18f * (float) Math.cos(a + 1)), h * (0.48f + 0.14f * (float) Math.sin(a + 2)), 0.9f);
        orb(c, 2, w * (0.30f + 0.22f * (float) Math.cos(a + 3)), h * (0.92f - 0.10f * (float) Math.sin(a)), 1f);
    }

    private void orb(Canvas c, int i, float x, float y, float s) {
        if (g[i] == null) return;
        c.save();
        c.translate(x, y);
        c.scale(s, s);
        p.setShader(g[i]);
        c.drawCircle(0, 0, radius, p);
        c.restore();
    }
}
