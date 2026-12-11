package com.tg.edit.box.jxs;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileInputStream;
import java.io.ByteArrayOutputStream;

public class CrashLog {
    public static void install(final Context c) {
        final Context app = c.getApplicationContext();
        final Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try (FileOutputStream o = new FileOutputStream(new File(app.getFilesDir(), "crash.txt"))) {
                o.write(("Thread: " + t.getName() + "\n" + Log.getStackTraceString(e)).getBytes("UTF-8"));
            } catch (Throwable ignored) { }
            if (old != null) old.uncaughtException(t, e);
        });
    }
    /** Returns the saved crash text and deletes it, or null. */
    public static String read(Context c) {
        File f = new File(c.getFilesDir(), "crash.txt");
        if (!f.exists()) return null;
        try (FileInputStream in = new FileInputStream(f); ByteArrayOutputStream b = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096]; int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            return b.toString("UTF-8");
        } catch (Throwable t) {
            return null;
        } finally {
            f.delete();
        }
    }
}
