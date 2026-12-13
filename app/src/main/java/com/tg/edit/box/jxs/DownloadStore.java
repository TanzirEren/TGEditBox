package com.tg.edit.box.jxs;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.media.MediaScannerConnection;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.webkit.MimeTypeMap;
import androidx.documentfile.provider.DocumentFile;
import org.drinkless.tdlib.TdApi;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

/** Download queue: max N parallel downloads, pause / resume / retry / cancel, Wi-Fi only, smart saving. */
public class DownloadStore {
    public static final int S_DL = 0, S_SAVE = 1, S_DONE = 2, S_FAIL = 3, S_QUEUED = 4, S_PAUSED = 5;

    public static class Task {
        public Asset item; public int progress, state, run;
        public String error = "", target = "";
        public Uri tree, saved;
        long lastBytes = -1;
    }
    public interface Listener { void onChanged(); }

    public static final List<Task> tasks = new ArrayList<>();
    private static final List<Listener> ls = new ArrayList<>();
    private static final ExecutorService io = Executors.newFixedThreadPool(3);
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static int active = 0;
    private static Context appCtx;
    private static Set<String> doneKeys;
    private static boolean netRegistered;

    /** Total bytes received this session (the Downloads tab turns this into a live speed). */
    public static long bytes;
    public static boolean waitingWifi;

    public static void add(Listener l) { ls.add(l); }
    public static void remove(Listener l) { ls.remove(l); }
    private static void changed() { for (Listener l : new ArrayList<>(ls)) l.onChanged(); }

    private static void ensureDone() { if (doneKeys == null) doneKeys = Prefs.done(); }
    public static boolean isDone(Asset a) { ensureDone(); return doneKeys.contains(a.key()); }

    /** Main thread. tree == null means the default Download/TG EditBox folder. */
    public static void enqueue(Context ctx, List<Asset> items, Uri tree) {
        appCtx = ctx.getApplicationContext();
        registerNet();
        String target = "Download/TG EditBox";
        if (tree != null) {
            DocumentFile d = DocumentFile.fromTreeUri(appCtx, tree);
            target = d != null && d.getName() != null ? d.getName() : "Custom folder";
        }
        for (Asset it : items) {
            boolean dup = false;
            for (Task x : tasks)
                if (x.item.fileId == it.fileId && (x.state == S_DL || x.state == S_QUEUED || x.state == S_SAVE || x.state == S_PAUSED)) dup = true;
            if (dup) continue;
            Task t = new Task();
            t.item = it; t.tree = tree; t.target = target; t.state = S_QUEUED;
            tasks.add(t);
        }
        changed();
        pump();
    }

    public static void pumpNow() { pump(); }

    private static void registerNet() {
        if (netRegistered || appCtx == null) return;
        netRegistered = true;
        try {
            ConnectivityManager cm = (ConnectivityManager) appCtx.getSystemService(Context.CONNECTIVITY_SERVICE);
            cm.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(Network n) { main.post(DownloadStore::pump); }
                @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities c) { main.post(DownloadStore::pump); }
            });
        } catch (Throwable ignored) { }
    }

    private static boolean wifiBlocked() {
        if (appCtx == null || !Prefs.bool("wifiOnly", false)) return false;
        try {
            ConnectivityManager cm = (ConnectivityManager) appCtx.getSystemService(Context.CONNECTIVITY_SERVICE);
            Network n = cm.getActiveNetwork();
            if (n == null) return true;
            NetworkCapabilities nc = cm.getNetworkCapabilities(n);
            return nc == null || !(nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
        } catch (Throwable t) { return false; }
    }

    private static void pump() {
        boolean blocked = wifiBlocked();
        if (blocked != waitingWifi) { waitingWifi = blocked; changed(); }
        if (blocked) return;
        for (Task t : new ArrayList<>(tasks)) {
            if (active >= Math.max(1, Prefs.parallel())) break;
            if (t.state == S_QUEUED) begin(t);
        }
    }

    private static void release() { active = Math.max(0, active - 1); pump(); }

    private static void begin(final Task t) {
        active++;
        t.state = S_DL; t.error = ""; t.lastBytes = -1;
        final int run = ++t.run;
        changed();
        TdManager.get().fetch(t.item.fileId, 32, new TdManager.FileListener() {
            @Override public boolean onFile(TdApi.File f) {
                if (t.run != run || t.state != S_DL) return true;
                long ds = f.local.downloadedSize;
                if (t.lastBytes < 0) t.lastBytes = ds;
                else if (ds > t.lastBytes) { bytes += ds - t.lastBytes; t.lastBytes = ds; }
                long total = Math.max(f.size, f.expectedSize);
                if (total > 0) t.progress = (int) Math.min(100, ds * 100 / total);
                if (f.local.isDownloadingCompleted) {
                    t.state = S_SAVE; t.progress = 100;
                    changed();
                    final String path = f.local.path;
                    io.execute(() -> save(t, path));
                    release();
                    return true;
                }
                changed();
                return false;
            }
            @Override public void onError(String e) {
                if (t.run != run || t.state != S_DL) return;
                t.state = S_FAIL; t.error = e;
                changed();
                release();
            }
        });
    }

    // ---- controls ----
    public static void pause(Task t) {
        if (t.state == S_DL) {
            t.state = S_PAUSED;
            TdManager.get().send(new TdApi.CancelDownloadFile(t.item.fileId, false), null);
            changed(); release();
        } else if (t.state == S_QUEUED) { t.state = S_PAUSED; changed(); }
    }
    public static void resume(Task t) {
        if (t.state == S_PAUSED || t.state == S_FAIL) { t.state = S_QUEUED; t.error = ""; changed(); pump(); }
    }
    public static void cancel(Task t) {
        boolean wasActive = t.state == S_DL;
        if (wasActive) {
            t.state = S_PAUSED;
            TdManager.get().send(new TdApi.CancelDownloadFile(t.item.fileId, false), null);
        }
        tasks.remove(t);
        changed();
        if (wasActive) release();
    }
    public static void pauseAll() { for (Task t : new ArrayList<>(tasks)) pause(t); }
    public static void resumeAll() { for (Task t : new ArrayList<>(tasks)) resume(t); }
    public static void clearFinished() {
        for (Task t : new ArrayList<>(tasks)) if (t.state == S_DONE) tasks.remove(t);
        changed();
    }

    // ---- saving ----
    private static String subFolder(Asset a) {
        switch (a.type) {
            case Asset.VIDEO: return "Videos";
            case Asset.AUDIO: return "Audio";
            case Asset.PHOTO: return "Images";
            case Asset.MOTION: return "Motion";
            default: return "Files";
        }
    }

    private static String finalName(Asset a) {
        String name = a.name.replace('/', '_');
        switch (Prefs.rename()) {
            case 1:
                if (a.chatTitle != null && !a.chatTitle.isEmpty())
                    name = a.chatTitle.replaceAll("[^\\p{L}\\p{N}]+", "_") + "_" + name;
                break;
            case 2:
                name = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(a.date * 1000L)) + "_" + name;
                break;
            case 3:
                name = String.format(Locale.US, "%03d_", Prefs.nextSeq()) + name;
                break;
            default:
        }
        return name;
    }

    private static void save(final Task t, String path) {
        Context c = appCtx;
        try {
            String name = finalName(t.item);
            String mime = mime(name);
            boolean org = Prefs.bool("organize", false);
            String sub = subFolder(t.item);
            Uri savedUri = null;
            if (t.tree != null) {
                DocumentFile dir = DocumentFile.fromTreeUri(c, t.tree);
                if (dir == null || !dir.canWrite()) throw new IOException("Folder not writable");
                if (org) {
                    DocumentFile s = dir.findFile(sub);
                    if (s == null || !s.isDirectory()) s = dir.createDirectory(sub);
                    if (s != null) dir = s;
                }
                DocumentFile out = dir.createFile(mime, name);
                if (out == null) throw new IOException("Cannot create file");
                savedUri = out.getUri();
                copy(c.getContentResolver().openOutputStream(savedUri), path);
            } else if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = c.getContentResolver();
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                v.put(MediaStore.Downloads.MIME_TYPE, mime);
                v.put(MediaStore.Downloads.RELATIVE_PATH, "Download/TG EditBox" + (org ? "/" + sub : ""));
                savedUri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (savedUri == null) throw new IOException("MediaStore insert failed");
                copy(cr.openOutputStream(savedUri), path);
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "TG EditBox" + (org ? "/" + sub : ""));
                dir.mkdirs();
                File out = new File(dir, name);
                int n = 1;
                while (out.exists()) out = new File(dir, n++ + "_" + name);
                copy(new FileOutputStream(out), path);
                MediaScannerConnection.scanFile(c, new String[]{out.getAbsolutePath()}, null, null);
            }
            final Uri done = savedUri;
            main.post(() -> {
                t.state = S_DONE; t.saved = done;
                ensureDone();
                doneKeys.add(t.item.key());
                Prefs.setDone(doneKeys);
                Prefs.addStat(t.item.type, t.item.size);
                changed();
            });
        } catch (final Exception e) {
            main.post(() -> { t.state = S_FAIL; t.error = String.valueOf(e.getMessage()); changed(); });
        }
    }

    private static void copy(OutputStream os, String path) throws IOException {
        if (os == null) throw new IOException("No output stream");
        try (InputStream is = new FileInputStream(path); OutputStream o = os) {
            byte[] b = new byte[256 * 1024]; int n;
            while ((n = is.read(b)) > 0) o.write(b, 0, n);
        }
    }

    public static String mimeOf(String name) { return mime(name); }
    public static void resetDone() { doneKeys = new HashSet<>(); Prefs.setDone(doneKeys); }

    private static String mime(String name) {
        int i = name.lastIndexOf('.');
        String e = i < 0 ? "" : name.substring(i + 1).toLowerCase();
        String m = MimeTypeMap.getSingleton().getMimeTypeFromExtension(e);
        return m == null ? "application/octet-stream" : m;
    }
}
