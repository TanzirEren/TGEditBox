package com.tg.edit.box.jxs;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.documentfile.provider.DocumentFile;
import androidx.fragment.app.Fragment;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class SettingsFragment extends Fragment {
    private static final int[] PAR = {1, 2, 4, 6, 8, 12};
    private static final String[] SORTS = {"Newest", "Oldest", "Largest", "Name A-Z"};
    private final ExecutorService bg = Executors.newSingleThreadExecutor();
    private final List<Runnable> refreshers = new ArrayList<>();
    private LinearLayout root;
    private Context ctx;
    private int delay = 0;

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle b) {
        View v = i.inflate(R.layout.fragment_settings, c, false);
        ctx = requireContext();
        root = v.findViewById(R.id.root);
        TextView head = text("Settings", R.style.T_Title);
        root.addView(head);
        themes(); folder(); speed(); saving(); display(); behavior(); stats(); storage(); account(); about();
        refreshAll();
        return v;
    }

    // ---------- helpers ----------
    private TextView text(String s, int style) {
        TextView t = new TextView(ctx, null, 0, style);
        t.setText(s);
        return t;
    }
    private LinearLayout.LayoutParams lp(int w, int h, int topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = UI.dp(ctx, topDp);
        return p;
    }
    private LinearLayout card(String title, String sub) {
        NeuLayout n = new NeuLayout(ctx, 18, 4);
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        int p = UI.dp(ctx, 12);
        col.setPadding(p, p, p, p);
        TextView t = text(title, R.style.T_Body);
        t.setTextSize(13);
        col.addView(t);
        if (sub != null) col.addView(text(sub, R.style.T_Small), lp(-2, -2, 4));
        n.addView(col, new FrameLayout.LayoutParams(-1, -2));
        root.addView(n, lp(-1, -2, 10));
        Anim.popIn(n, Math.min(delay++ * 60L, 420));
        return col;
    }
    private LinearLayout scrollRow(LinearLayout col) {
        HorizontalScrollView h = new HorizontalScrollView(ctx);
        h.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        h.addView(row, new FrameLayout.LayoutParams(-2, -2));
        col.addView(h, lp(-1, -2, 8));
        return row;
    }
    private void label(LinearLayout col, String s) { col.addView(text(s, R.style.T_Body), lp(-2, -2, 10)); }
    private void chips(LinearLayout col, String[] labels, final IntSupplier cur, final IntConsumer pick) {
        LinearLayout row = scrollRow(col);
        final List<NeuLayout> list = new ArrayList<>();
        for (int k = 0; k < labels.length; k++) {
            final int idx = k;
            NeuLayout ch = UI.chip(ctx, labels[k]);
            ch.setOnClickListener(x -> { pick.accept(idx); refreshAll(); });
            row.addView(ch); list.add(ch);
        }
        refreshers.add(() -> { for (int k = 0; k < list.size(); k++) UI.chipActive(list.get(k), k == cur.getAsInt()); });
    }
    private void toggle(LinearLayout col, String title, String desc, final String key, boolean def) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout txt = new LinearLayout(ctx);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(text(title, R.style.T_Body));
        txt.addView(text(desc, R.style.T_Small));
        row.addView(txt, new LinearLayout.LayoutParams(0, -2, 1f));
        SwitchCompat sw = new SwitchCompat(ctx);
        sw.setChecked(Prefs.bool(key, def));
        sw.setOnCheckedChangeListener((b, on) -> Prefs.setBool(key, on));
        row.addView(sw);
        col.addView(row, lp(-1, -2, 12));
    }
    private TextView button(LinearLayout col, String label, View.OnClickListener l) {
        TextView b = new TextView(ctx, null, 0, R.style.T_Btn);
        b.setText(label);
        int h = UI.dp(ctx, 20), v = UI.dp(ctx, 10);
        b.setPadding(h, v, h, v);
        b.setOnClickListener(l);
        Anim.press(b);
        col.addView(b, lp(-2, -2, 10));
        return b;
    }
    private void refreshAll() { for (Runnable r : refreshers) r.run(); }

    // ---------- sections ----------
    private void themes() {
        LinearLayout col = card("Appearance", "Slide to pick a theme");
        LinearLayout row = scrollRow(col);
        for (int i = 0; i < Themes.NAMES.length; i++) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(UI.dp(ctx, 104), UI.dp(ctx, 140));
            p.setMarginEnd(UI.dp(ctx, 10));
            View card = themeCard(i);
            row.addView(card, p);
            Anim.popIn(card, 80L * i);
        }
    }
    private View themeCard(final int i) {
        boolean sel = Prefs.theme() == i;
        FrameLayout f = new FrameLayout(ctx);
        GradientDrawable bgd = new GradientDrawable();
        bgd.setCornerRadius(UI.dp(ctx, 16));
        bgd.setColor(Themes.BG[i]);
        bgd.setStroke(UI.dp(ctx, sel ? 2 : 1), sel ? Themes.ACCENT[i] : Themes.LIGHT[i]);
        f.setBackground(bgd);
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        View surface = new View(ctx);
        GradientDrawable sd = new GradientDrawable();
        sd.setCornerRadius(UI.dp(ctx, 10)); sd.setColor(Themes.SURFACE[i]);
        sd.setStroke(1, Themes.LIGHT[i]);
        surface.setBackground(sd);
        col.addView(surface, new LinearLayout.LayoutParams(UI.dp(ctx, 78), UI.dp(ctx, 42)));
        View pill = new View(ctx);
        GradientDrawable pd = new GradientDrawable();
        pd.setCornerRadius(UI.dp(ctx, 8)); pd.setColor(Themes.ACCENT[i]);
        pill.setBackground(pd);
        col.addView(pill, lp(UI.dp(ctx, 54), UI.dp(ctx, 12), 10));
        TextView name = new TextView(ctx);
        name.setText(Themes.NAMES[i]); name.setTextSize(11); name.setTextColor(Themes.TEXT[i]);
        col.addView(name, lp(-2, -2, 12));
        if (sel) {
            TextView ok = new TextView(ctx);
            ok.setText("\u2713 Active"); ok.setTextSize(10); ok.setTextColor(Themes.ACCENT[i]);
            col.addView(ok, lp(-2, -2, 2));
        }
        f.addView(col, new FrameLayout.LayoutParams(-1, -1));
        Anim.press(f);
        f.setOnClickListener(x -> {
            if (Prefs.theme() == i) return;
            Prefs.setTheme(i);
            requireActivity().recreate();
        });
        return f;
    }

    private void folder() {
        LinearLayout col = card("Download folder", "Where files are saved");
        chips(col, DownloadHelper.MODE_NAMES, Prefs::folderMode, Prefs::setFolderMode);
        final TextView desc = text("", R.style.T_Small), name = text("", R.style.T_Body);
        col.addView(desc, lp(-2, -2, 8));
        col.addView(name, lp(-2, -2, 6));
        button(col, "Choose folder", x -> ((BaseActivity) requireActivity()).pickFolder(u -> refreshAll()));
        refreshers.add(() -> {
            desc.setText(DownloadHelper.MODE_DESC[Prefs.folderMode()]);
            Uri u = Prefs.folderUri();
            String n = "Not chosen yet";
            if (u != null) { DocumentFile d = DocumentFile.fromTreeUri(ctx, u); if (d != null && d.getName() != null) n = d.getName(); }
            name.setText("Saved folder: " + n + "   |   Default: Download/TG EditBox");
        });
    }

    private void speed() {
        LinearLayout col = card("Parallel downloads", "More files at once is faster, but too many can trigger Telegram rate limits");
        String[] labels = new String[PAR.length];
        for (int i = 0; i < PAR.length; i++) labels[i] = PAR[i] + (PAR[i] == 1 ? " file" : " files");
        chips(col, labels, () -> {
            for (int i = 0; i < PAR.length; i++) if (PAR[i] == Prefs.parallel()) return i;
            return 2;
        }, i -> { Prefs.setParallel(PAR[i]); DownloadStore.pumpNow(); });
    }

    private void display() {
        LinearLayout col = card("Display", "Grid and sort apply next time you open a channel");
        label(col, "Interface style");
        chips(col, new String[]{"Glass (iOS)", "Neumorphic"}, () -> Prefs.bool("glass", true) ? 0 : 1, i -> {
            boolean g = i == 0;
            if (g == Prefs.bool("glass", true)) return;
            Prefs.setBool("glass", g);
            requireActivity().recreate();
        });
        toggle(col, "Animated background", "Slow moving colour glow behind the glass (applies on next screen)", "aurora", true);
        label(col, "Grid columns");
        chips(col, new String[]{"2", "3", "4"}, () -> Prefs.columns() - 2, i -> Prefs.setColumns(i + 2));
        label(col, "Default sort");
        chips(col, SORTS, Prefs::defSort, Prefs::setDefSort);
        toggle(col, "Show file names", "Names under each thumbnail", "names", true);
    }

    private void saving() {
        LinearLayout col = card("Smart saving", "How your files are named and organised");
        toggle(col, "Organise by type", "Saves into Videos, Audio, Images, Motion and Files sub-folders", "organize", false);
        label(col, "Rename saved files");
        chips(col, new String[]{"Original", "Channel_name", "Date_name", "001_name"}, Prefs::rename, Prefs::setRename);
    }

    private void stats() {
        LinearLayout col = card("Your stats", "Everything you saved with TG EditBox");
        final TextView t = text("", R.style.T_Body);
        col.addView(t, lp(-2, -2, 8));
        refreshers.add(() -> {
            int n = 0;
            for (int i = 1; i <= 5; i++) n += Prefs.statCount(i);
            long b = Prefs.statBytes();
            t.setText(n + " files saved  \u2022  " + (b <= 0 ? "0 KB" : UI.size(b)) + "\nVideos " + Prefs.statCount(Asset.VIDEO)
                + "   Audio " + Prefs.statCount(Asset.AUDIO) + "   Photos " + Prefs.statCount(Asset.PHOTO)
                + "   Files " + Prefs.statCount(Asset.FILE) + "   Motion " + Prefs.statCount(Asset.MOTION));
        });
        button(col, "Reset stats", x -> { Prefs.resetStats(); refreshAll(); });
    }

    private void behavior() {
        LinearLayout col = card("Behavior", null);
        toggle(col, "Download on Wi-Fi only", "Queued files wait until you are on Wi-Fi or Ethernet", "wifiOnly", false);
        toggle(col, "Skip already downloaded", "Files you saved before are not downloaded again", "skipDone", true);
        toggle(col, "Confirm big batches", "Ask before downloading more than 50 files", "confirmBig", true);
        toggle(col, "Auto-play previews", "Start video and audio as soon as they load", "autoplay", true);
        toggle(col, "Keep screen on in preview", "Screen stays awake while previewing", "keepOn", true);
    }

    private File cacheDir() {
        File e = ctx.getExternalFilesDir("td_files");
        return e != null ? e : new File(ctx.getFilesDir(), "td_files");
    }
    private static long dirSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long s = 0; File[] l = f.listFiles();
        if (l != null) for (File x : l) s += dirSize(x);
        return s;
    }
    private static void deleteRec(File f) {
        File[] l = f.listFiles();
        if (l != null) for (File x : l) deleteRec(x);
        f.delete();
    }

    private void storage() {
        LinearLayout col = card("Storage", "Telegram keeps a cache of everything you preview");
        final TextView size = text("Cache: calculating...", R.style.T_Body);
        col.addView(size, lp(-2, -2, 8));
        refreshers.add(() -> bg.execute(() -> {
            final long n = dirSize(cacheDir());
            if (isAdded()) requireActivity().runOnUiThread(() -> size.setText("Cache: " + UI.size(Math.max(n, 1))));
        }));
        button(col, "Clear cache", x -> new AlertDialog.Builder(requireContext())
            .setTitle("Clear Telegram cache?")
            .setMessage("Previewed files will be downloaded again when needed. Files you already saved are not touched.")
            .setPositiveButton("Clear", (d, w) -> bg.execute(() -> {
                File[] l = cacheDir().listFiles();
                if (l != null) for (File f : l) if (!"temp".equals(f.getName())) deleteRec(f);
                if (isAdded()) requireActivity().runOnUiThread(this::refreshAll);
            }))
            .setNegativeButton("Cancel", null).show());
        button(col, "Reset downloaded history", x -> {
            DownloadStore.resetDone();
            Toast.makeText(ctx, "History cleared", Toast.LENGTH_SHORT).show();
        });
    }

    private void account() {
        LinearLayout col = card("Account", "Logging out clears the local Telegram session on this phone");
        button(col, "Log out", x -> new AlertDialog.Builder(requireContext())
            .setTitle("Log out?")
            .setPositiveButton("Log out", (d, w) -> TdManager.get().logout())
            .setNegativeButton("Cancel", null).show());
    }

    private void about() {
        TextView t = text("TG EditBox 1.0.1", R.style.T_Small);
        t.setGravity(Gravity.CENTER);
        root.addView(t, lp(-1, -2, 16));
    }
}
