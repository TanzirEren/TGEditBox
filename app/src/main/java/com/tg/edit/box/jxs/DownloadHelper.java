package com.tg.edit.box.jxs;

import android.content.UriPermission;
import android.net.Uri;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.documentfile.provider.DocumentFile;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class DownloadHelper {
    public static final int ONCE = 0, ASK = 1, PICKER = 2, ALWAYS = 3;
    public static final String[] MODE_NAMES = {"Select once", "Ask every time", "Open picker every time", "Always default"};
    public static final String[] MODE_DESC = {
        "Pick a folder the first time, then reuse it silently.",
        "Every download asks: use saved folder or choose another.",
        "Every download opens the folder picker.",
        "Always saves to Download/TG EditBox, never asks."};

    public static void download(BaseActivity a, Asset it) { downloadMany(a, Collections.singletonList(it)); }

    public static void downloadMany(final BaseActivity a, List<Asset> input) {
        final List<Asset> list = new java.util.ArrayList<>();
        int skipped = 0;
        for (Asset x : input) {
            if (Prefs.bool("skipDone", true) && DownloadStore.isDone(x)) skipped++; else list.add(x);
        }
        if (skipped > 0) Toast.makeText(a, skipped + " already downloaded, skipped", Toast.LENGTH_SHORT).show();
        if (list.isEmpty()) return;
        if (list.size() > 50 && Prefs.bool("confirmBig", true)) {
            new AlertDialog.Builder(a).setTitle("Download " + list.size() + " files?")
                .setPositiveButton("Download", (d, w) -> start(a, list))
                .setNegativeButton("Cancel", null).show();
        } else start(a, list);
    }

    private static void start(final BaseActivity a, final List<Asset> list) {
        choose(a, uri -> {
            DownloadStore.enqueue(a, list, uri);
            Toast.makeText(a, list.size() + (list.size() == 1 ? " file" : " files") + " added to downloads", Toast.LENGTH_SHORT).show();
        });
    }

    /** cb gets null for the default folder, or a tree Uri. */
    static void choose(final BaseActivity a, final Consumer<Uri> cb) {
        int mode = Prefs.folderMode();
        final Uri saved = Prefs.folderUri();
        final boolean ok = saved != null && hasPerm(a, saved);
        if (mode == ALWAYS) { cb.accept(null); return; }
        if (mode == ONCE && ok) { cb.accept(saved); return; }
        if (mode == ASK && ok) {
            DocumentFile d = DocumentFile.fromTreeUri(a, saved);
            new AlertDialog.Builder(a).setTitle("Save to folder")
                .setMessage(d != null && d.getName() != null ? d.getName() : "Saved folder")
                .setPositiveButton("Use this", (x, y) -> cb.accept(saved))
                .setNegativeButton("Choose other", (x, y) -> a.pickFolder(cb))
                .setNeutralButton("Cancel", null).show();
            return;
        }
        a.pickFolder(cb);
    }

    public static boolean hasPerm(BaseActivity a, Uri u) {
        for (UriPermission p : a.getContentResolver().getPersistedUriPermissions())
            if (p.getUri().equals(u) && p.isWritePermission()) return true;
        return false;
    }
}
