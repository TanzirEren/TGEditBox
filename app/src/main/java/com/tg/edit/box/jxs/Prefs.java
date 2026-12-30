package com.tg.edit.box.jxs;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
public class Prefs {
    private static SharedPreferences sp;
    public static void init(Context c) { sp = c.getApplicationContext().getSharedPreferences("tgeb", 0); }
    public static int apiId() { return sp.getInt("api_id", 0); }
    public static String apiHash() { return sp.getString("api_hash", ""); }
    public static void setApi(int id, String h) { sp.edit().putInt("api_id", id).putString("api_hash", h).apply(); }
    public static int folderMode() { return sp.getInt("fmode", 0); }
    public static void setFolderMode(int m) { sp.edit().putInt("fmode", m).apply(); }
    public static Uri folderUri() { String s = sp.getString("furi", null); return s == null ? null : Uri.parse(s); }
    public static void setFolderUri(Uri u) { sp.edit().putString("furi", u == null ? null : u.toString()).apply(); }
    public static int parallel() { return sp.getInt("par", 4); }
    public static void setParallel(int n) { sp.edit().putInt("par", n).apply(); }
    public static java.util.Set<String> favs() { return new java.util.HashSet<>(sp.getStringSet("favs", new java.util.HashSet<String>())); }
    public static void setFavs(java.util.Set<String> s) { sp.edit().putStringSet("favs", new java.util.HashSet<>(s)).apply(); }
    public static java.util.Set<String> done() { return new java.util.HashSet<>(sp.getStringSet("done", new java.util.HashSet<String>())); }
    public static void setDone(java.util.Set<String> s) { sp.edit().putStringSet("done", new java.util.HashSet<>(s)).apply(); }
    public static int theme() { return sp.getInt("theme2", 11); }
    public static void setTheme(int i) { sp.edit().putInt("theme2", i).apply(); }
    public static int columns() { return sp.getInt("cols", 3); }
    public static void setColumns(int n) { sp.edit().putInt("cols", n).apply(); }
    public static int defSort() { return sp.getInt("dsort", 0); }
    public static void setDefSort(int n) { sp.edit().putInt("dsort", n).apply(); }
    public static boolean bool(String k, boolean def) { return sp.getBoolean(k, def); }
    public static void setBool(String k, boolean v) { sp.edit().putBoolean(k, v).apply(); }
    public static java.util.Set<String> pins() { return new java.util.HashSet<>(sp.getStringSet("pins", new java.util.HashSet<String>())); }
    public static void setPins(java.util.Set<String> s) { sp.edit().putStringSet("pins", new java.util.HashSet<>(s)).apply(); }
    public static int rename() { return sp.getInt("rename", 0); }
    public static void setRename(int i) { sp.edit().putInt("rename", i).apply(); }
    public static int nextSeq() { int n = sp.getInt("seq", 0) + 1; sp.edit().putInt("seq", n).apply(); return n; }
    public static void addStat(int type, long bytes) {
        sp.edit().putInt("sn" + type, sp.getInt("sn" + type, 0) + 1)
            .putLong("sb", sp.getLong("sb", 0) + bytes).apply();
    }
    public static int statCount(int type) { return sp.getInt("sn" + type, 0); }
    public static long statBytes() { return sp.getLong("sb", 0); }
    public static void resetStats() {
        SharedPreferences.Editor e = sp.edit();
        for (int i = 0; i <= 6; i++) e.remove("sn" + i);
        e.remove("sb").apply();
    }
}
