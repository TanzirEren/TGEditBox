package com.tg.edit.box.jxs;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.InputStream;
import java.util.List;

/** Launcher screen. Pure code, no TDLib: shows the last crash (Java or native) if there was one, else opens Splash. */
public class DiagActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String report = null;
        try { report = collect(); } catch (Throwable ignored) { }
        if (report == null) { openSplash(); return; }
        final String text = report;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#120D0E"));
        int p = (int) (14 * getResources().getDisplayMetrics().density);
        root.setPadding(p, p * 2, p, p);

        TextView title = new TextView(this);
        title.setText("TG EditBox crashed last time. Copy this report and send it to the developer.");
        title.setTextColor(Color.parseColor("#F5F0F0"));
        title.setTextSize(13);
        root.addView(title);

        ScrollView sv = new ScrollView(this);
        TextView body = new TextView(this);
        body.setText(text);
        body.setTextSize(10);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextColor(Color.parseColor("#A89A9B"));
        body.setTextIsSelectable(true);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        Button copy = new Button(this); copy.setText("Copy");
        Button go = new Button(this); go.setText("Continue");
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(go, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(row);
        setContentView(root);

        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("TG EditBox crash", text));
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
        });
        go.setOnClickListener(v -> openSplash());
    }

    private void openSplash() {
        startActivity(new Intent(this, SplashActivity.class));
        finish();
    }

    private String collect() {
        StringBuilder sb = new StringBuilder();
        String java = CrashLog.read(this);
        if (java != null) sb.append("== Java crash ==\n").append(java).append("\n");
        if (Build.VERSION.SDK_INT >= 30) {
            String exit = lastExit();
            if (exit != null) sb.append("== Last process exit ==\n").append(exit);
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    private String lastExit() {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        List<ApplicationExitInfo> list = am.getHistoricalProcessExitReasons(getPackageName(), 0, 5);
        SharedPreferences sp = getSharedPreferences("diag", 0);
        long seen = sp.getLong("seen", 0);
        if (list == null) return null;
        for (ApplicationExitInfo i : list) {
            if (i.getTimestamp() <= seen) break;
            int r = i.getReason();
            boolean bad = r == ApplicationExitInfo.REASON_CRASH || r == ApplicationExitInfo.REASON_CRASH_NATIVE
                || r == ApplicationExitInfo.REASON_ANR || r == ApplicationExitInfo.REASON_INITIALIZATION_FAILURE
                || r == ApplicationExitInfo.REASON_SIGNALED;
            if (!bad) continue;
            sp.edit().putLong("seen", i.getTimestamp()).apply();
            StringBuilder sb = new StringBuilder();
            sb.append("reason=").append(r).append(" (4=java crash, 5=native crash, 6=anr, 2=signal)\n");
            sb.append("status=").append(i.getStatus()).append("\n");
            sb.append("description=").append(i.getDescription()).append("\n");
            try {
                InputStream in = i.getTraceInputStream();
                if (in != null) {
                    byte[] buf = new byte[40000];
                    int n = in.read(buf);
                    if (n > 0) {
                        StringBuilder t = new StringBuilder();
                        for (int k = 0; k < n; k++) {
                            char c = (char) (buf[k] & 0xff);
                            t.append(c >= 32 && c < 127 ? c : (c == '\n' ? '\n' : ' '));
                        }
                        sb.append("trace:\n").append(t.toString().replaceAll(" {3,}", "  "));
                    }
                    in.close();
                }
            } catch (Throwable ignored) { }
            return sb.toString();
        }
        return null;
    }
}
