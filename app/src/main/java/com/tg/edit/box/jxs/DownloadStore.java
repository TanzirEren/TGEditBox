package com.tg.edit.box.jxs;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.media.MediaScannerConnection;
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
import java.util.*;
import java.util.concurrent.*;

public class DownloadStore {
    public static class Task {
        public Asset item; public int progress, state; // 0 downloading, 1 saving, 2 done, 3 failed
        public String error = "", target = "";
    }
    public interface Listener { void onChanged(); }
    public static final List<Task> tasks = new ArrayList<>();
    private static final List<Listener> ls = new ArrayList<>();
    private static final ExecutorService io = Executors.newFixedThreadPool(3);
    private static final Handler main = new Handler(Looper.getMainLooper());

    public static void add(Listener l) { ls.add(l); }
    public static void remove(Listener l) { ls.remove(l); }
    private static void changed() { for (Listener l : new ArrayList<>(ls)) l.onChanged(); }

    /** tree == null means the default Download/TG EditBox folder. Main thread. */
    public static void start(final Context ctx, Asset it, final Uri tree) {
        final Context app = ctx.getApplicationContext();
        final Task t = new Task();
        t.item = it;
        t.target = tree == null ? "Download/TG EditBox" : (DocumentFile.fromTreeUri(app, tree) != null ? DocumentFile.fromTreeUri(app, tree).getName() : "Custom folder");
        tasks.add(0, t); changed();
        TdManager.get().fetch(it.fileId, 32, new TdManager.FileListener() {
            @Override public boolean onFile(TdApi.File f) {
                long total = Math.max(f.size, f.expectedSize);
                if (total > 0) t.progress = (int) Math.min(100, f.local.downloadedSize * 100 / total);
                if (f.local.isDownloadingCompleted && t.state == 0) {
                    t.state = 1; t.progress = 100; changed();
                    final String path = f.local.path;
                    io.execute(() -> save(app, t, path, tree));
                    return true;
                }
                changed();
                return false;
            }
            @Override public void onError(String e) { t.state = 3; t.error = e; changed(); }
        });
    }

    private static void save(Context c, final Task t, String path, Uri tree) {
        try {
            String name = t.item.name.replace('/', '_');
            String mime = mime(name);
            if (tree != null) {
                DocumentFile dir = DocumentFile.fromTreeUri(c, tree);
                if (dir == null || !dir.canWrite()) throw new IOException("Folder not writable");
                DocumentFile out = dir.createFile(mime, name);
                if (out == null) throw new IOException("Cannot create file");
                copy(c.getContentResolver().openOutputStream(out.getUri()), path);
            } else if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = c.getContentResolver();
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                v.put(MediaStore.Downloads.MIME_TYPE, mime);
                v.put(MediaStore.Downloads.RELATIVE_PATH, "Download/TG EditBox");
                Uri u = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (u == null) throw new IOException("MediaStore insert failed");
                copy(cr.openOutputStream(u), path);
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "TG EditBox");
                dir.mkdirs();
                File out = new File(dir, name);
                int n = 1;
                while (out.exists()) out = new File(dir, n++ + "_" + name);
                copy(new FileOutputStream(out), path);
                MediaScannerConnection.scanFile(c, new String[]{out.getAbsolutePath()}, null, null);
            }
            main.post(() -> { t.state = 2; changed(); });
        } catch (final Exception e) {
            main.post(() -> { t.state = 3; t.error = String.valueOf(e.getMessage()); changed(); });
        }
    }

    private static void copy(OutputStream os, String path) throws IOException {
        if (os == null) throw new IOException("No output stream");
        try (InputStream is = new FileInputStream(path); OutputStream o = os) {
            byte[] b = new byte[256 * 1024]; int n;
            while ((n = is.read(b)) > 0) o.write(b, 0, n);
        }
    }

    private static String mime(String name) {
        int i = name.lastIndexOf('.');
        String e = i < 0 ? "" : name.substring(i + 1).toLowerCase();
        String m = MimeTypeMap.getSingleton().getMimeTypeFromExtension(e);
        return m == null ? "application/octet-stream" : m;
    }
}
