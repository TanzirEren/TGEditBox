package com.tg.edit.box.jxs;

import android.graphics.Color;

public class Themes {
    public static final String[] NAMES = {"Dark Red", "Midnight", "Emerald", "Violet", "AMOLED", "Light"};
    public static final int[] STYLES = {R.style.AppTheme, R.style.Theme_TG_Midnight, R.style.Theme_TG_Emerald, R.style.Theme_TG_Violet, R.style.Theme_TG_Amoled, R.style.Theme_TG_Light};
    public static final int[] BG = {Color.parseColor("#120D0E"), Color.parseColor("#0B1020"), Color.parseColor("#0A1411"), Color.parseColor("#120B1A"), Color.parseColor("#000000"), Color.parseColor("#E9EDF2")};
    public static final int[] SURFACE = {Color.parseColor("#1B1415"), Color.parseColor("#131A2E"), Color.parseColor("#11201B"), Color.parseColor("#1B1226"), Color.parseColor("#0A0A0A"), Color.parseColor("#E9EDF2")};
    public static final int[] LIGHT = {Color.parseColor("#2B2123"), Color.parseColor("#1E2842"), Color.parseColor("#1C332B"), Color.parseColor("#2B1D3B"), Color.parseColor("#1A1A1A"), Color.parseColor("#FFFFFF")};
    public static final int[] ACCENT = {Color.parseColor("#C0262F"), Color.parseColor("#3D7BFF"), Color.parseColor("#17B26A"), Color.parseColor("#9B5CFF"), Color.parseColor("#E5383B"), Color.parseColor("#D32F3C")};
    public static final int[] TEXT = {Color.parseColor("#F5F0F0"), Color.parseColor("#EAF0FF"), Color.parseColor("#E9F7F0"), Color.parseColor("#F1EAFF"), Color.parseColor("#FFFFFF"), Color.parseColor("#1D222B")};
    public static int style(int i) { return STYLES[Math.max(0, Math.min(i, STYLES.length - 1))]; }
}
