package com.tg.edit.box.jxs;

import android.content.Context;
import android.widget.TextView;
public class UI {
    public static int dp(Context c, float v) { return (int) (v * c.getResources().getDisplayMetrics().density + .5f); }
    public static NeuLayout chip(Context c, String text) {
        NeuLayout n = new NeuLayout(c, 12, 3);
        TextView tv = new TextView(c);
        tv.setText(text); tv.setTextSize(11); tv.setTextColor(c.getColor(R.color.dim));
        tv.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        n.addView(tv); Anim.press(n);
        return n;
    }
    public static void chipActive(NeuLayout n, boolean a) {
        n.setActive(a);
        ((TextView) n.getChildAt(0)).setTextColor(n.getContext().getColor(a ? R.color.white : R.color.dim));
        if (a) Anim.bounce(n);
    }
    public static String size(long b) {
        if (b <= 0) return "";
        if (b < 1024 * 1024) return (b / 1024) + " KB";
        if (b < 1024L * 1024 * 1024) return String.format("%.1f MB", b / 1048576f);
        return String.format("%.2f GB", b / 1073741824f);
    }
}
