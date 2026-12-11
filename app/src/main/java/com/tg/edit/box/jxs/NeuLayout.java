package com.tg.edit.box.jxs;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.*;
import android.util.AttributeSet;
import android.widget.FrameLayout;
public class NeuLayout extends FrameLayout {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float radius, depth;
    private int base, lightC, darkC, activeC;
    private boolean active;

    public NeuLayout(Context c) { this(c, 14, 4); }
    public NeuLayout(Context c, float radiusDp, float depthDp) {
        super(c);
        float d = c.getResources().getDisplayMetrics().density;
        init(c, radiusDp * d, depthDp * d, c.getColor(R.color.surface));
    }
    public NeuLayout(Context c, AttributeSet a) {
        super(c, a);
        float d = c.getResources().getDisplayMetrics().density;
        TypedArray t = c.obtainStyledAttributes(a, R.styleable.NeuLayout);
        float rad = t.getDimension(R.styleable.NeuLayout_neuRadius, 16 * d);
        float dep = t.getDimension(R.styleable.NeuLayout_neuDepth, 5 * d);
        int col = t.getColor(R.styleable.NeuLayout_neuColor, c.getColor(R.color.surface));
        t.recycle();
        init(c, rad, dep, col);
    }
    private void init(Context c, float rad, float dep, int col) {
        radius = rad; depth = dep; base = col;
        lightC = c.getColor(R.color.shadow_light);
        darkC = c.getColor(R.color.shadow_dark);
        activeC = c.getColor(R.color.accent_dark);
        setWillNotDraw(false);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        int i = inset();
        setPadding(getPaddingLeft() + i, getPaddingTop() + i, getPaddingRight() + i, getPaddingBottom() + i);
    }
    private int inset() { return (int) (depth * 1.7f); }
    public void setActive(boolean a) { active = a; invalidate(); }
    @Override protected void onDraw(Canvas c) {
        float i = inset();
        r.set(i, i, getWidth() - i, getHeight() - i);
        float blur = depth * 1.6f;
        p.setColor(base); p.setShadowLayer(blur, -depth, -depth, lightC);
        c.drawRoundRect(r, radius, radius, p);
        p.setShadowLayer(blur, depth, depth, darkC);
        c.drawRoundRect(r, radius, radius, p);
        p.clearShadowLayer();
        p.setColor(active ? activeC : base);
        c.drawRoundRect(r, radius, radius, p);
    }
}
