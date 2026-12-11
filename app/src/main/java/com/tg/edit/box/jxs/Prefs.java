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
}
