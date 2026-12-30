package com.tg.edit.box.jxs;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.*;
import android.os.Build;
import android.util.AttributeSet;
import android.widget.FrameLayout;

/** Card that draws iOS-style frosted glass (default) or classic neumorphism. */
public class NeuLayout extends FrameLayout {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    private float radius, depth;
    private int base, lightC, darkC, activeC, accent;
    private boolean active, glass, light, strong;
    private Shader hi, edge;

    public NeuLayout(Context c) { this(c, 14, 4); }
    public NeuLayout(Context c, float radiusDp, float depthDp) {
        super(c);
        float d = c.getResources().getDisplayMetrics().density;
        init(c, radiusDp * d, depthDp * d, UI.attr(c, R.attr.appSurface));
    }
    public NeuLayout(Context c, AttributeSet a) {
        super(c, a);
        float d = c.getResources().getDisplayMetrics().density;
        TypedArray t = c.obtainStyledAttributes(a, R.styleable.NeuLayout);
        float rad = t.getDimension(R.styleable.NeuLayout_neuRadius, 16 * d);
        float dep = t.getDimension(R.styleable.NeuLayout_neuDepth, 5 * d);
        int col = t.getColor(R.styleable.NeuLayout_neuColor, UI.attr(c, R.attr.appSurface));
        t.recycle();
        init(c, rad, dep, col);
    }
    private void init(Context c, float rad, float dep, int col) {
        radius = rad; depth = dep; base = col;
        lightC = UI.attr(c, R.attr.appLight);
        darkC = UI.attr(c, R.attr.appDark);
        activeC = UI.attr(c, R.attr.appAccentDark);
        accent = UI.attr(c, R.attr.appAccent);
        glass = Prefs.bool("glass", true);
        light = Color.luminance(UI.attr(c, R.attr.appBg)) > 0.6f;
        setWillNotDraw(false);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        int i = inset();
        setPadding(getPaddingLeft() + i, getPaddingTop() + i, getPaddingRight() + i, getPaddingBottom() + i);
    }
    private int inset() { return (int) (depth * (glass ? 2.4f : 1.7f)); }
    public void setActive(boolean a) { active = a; invalidate(); }
    /** More opaque glass, for things floating over scrolling content (the dock). */
    public void setStrong(boolean s) { strong = s; invalidate(); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        float i = inset();
        r.set(i, i, w - i, h - i);
        hi = new LinearGradient(r.left, r.top, r.right, r.bottom,
            new int[]{light ? 0x66FFFFFF : 0x38FFFFFF, 0x00FFFFFF, light ? 0x22FFFFFF : 0x12FFFFFF}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        edge = new LinearGradient(r.left, r.top, r.right, r.bottom,
            new int[]{light ? 0xFFFFFFFF : 0x99FFFFFF, light ? 0x55FFFFFF : 0x14FFFFFF}, null, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas c) {
        float i = inset();
        r.set(i, i, getWidth() - i, getHeight() - i);
        if (glass) drawGlass(c); else drawNeu(c);
    }

    private void drawGlass(Canvas c) {
        path.reset();
        path.addRoundRect(r, radius, radius, Path.Direction.CW);
        // soft drop shadow outside the glass
        c.save();
        if (Build.VERSION.SDK_INT >= 26) c.clipOutPath(path); else c.clipPath(path, Region.Op.DIFFERENCE);
        p.reset(); p.setAntiAlias(true);
        p.setColor(light ? 0x40384A6E : 0x66000000);
        p.setMaskFilter(new BlurMaskFilter(Math.max(2f, depth * 1.9f), BlurMaskFilter.Blur.NORMAL));
        c.translate(0, depth * 0.8f);
        c.drawPath(path, p);
        c.restore();
        // thick glossy slab: coloured body, top highlight, bevel
        p.reset(); p.setAntiAlias(true);
        int top = light ? (strong ? 0xF5FFFFFF : 0xD9FFFFFF) : (strong ? 0xEE3A3436 : 0x38FFFFFF);
        int bottom = light ? (strong ? 0xEBE9E8F6 : 0x8CECEBF8) : (strong ? 0xEE161214 : 0x12FFFFFF);
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, top, bottom, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
        if (active) { p.setColor(accent); c.drawPath(path, p); }
        c.save(); c.clipPath(path);
        float gh = Math.min(r.height() * 0.5f, radius * 1.6f);
        p.setShader(new LinearGradient(0, r.top, 0, r.top + gh, light || active ? 0x66FFFFFF : 0x24FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRect(r.left, r.top, r.right, r.top + gh, p);
        c.restore();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(getResources().getDisplayMetrics().density * 1.3f);
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, light ? 0xFFFFFFFF : 0x80FFFFFF, light ? 0x30606090 : 0x22000000, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
    }

    private void drawNeu(Canvas c) {
        p.reset(); p.setAntiAlias(true);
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
