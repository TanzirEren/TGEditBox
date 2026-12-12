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
    public static int theme() { return sp.getInt("theme", 0); }
    public static void setTheme(int i) { sp.edit().putInt("theme", i).apply(); }
    public static int columns() { return sp.getInt("cols", 3); }
    public static void setColumns(int n) { sp.edit().putInt("cols", n).apply(); }
    public static int defSort() { return sp.getInt("dsort", 0); }
    public static void setDefSort(int n) { sp.edit().putInt("dsort", n).apply(); }
    public static boolean bool(String k, boolean def) { return sp.getBoolean(k, def); }
    public static void setBool(String k, boolean v) { sp.edit().putBoolean(k, v).apply(); }
}
