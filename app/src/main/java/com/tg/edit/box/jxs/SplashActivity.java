package com.tg.edit.box.jxs;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity implements TdManager.AuthListener {
    private boolean minDone, went, blocked;
    private final Handler h = new Handler(Looper.getMainLooper());
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_splash);
        View logo = findViewById(R.id.logo), t = findViewById(R.id.title), g = findViewById(R.id.tag);
        logo.setScaleX(.3f); logo.setScaleY(.3f); logo.setAlpha(0f);
        logo.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(700).setInterpolator(new OvershootInterpolator(1.6f)).start();
        Anim.popIn(t, 350); Anim.popIn(g, 520);
        TdManager.get().start(getApplicationContext());
        TdManager.get().addAuth(this);
        String report = CrashLog.read(this);
        if (report == null) report = TdManager.get().initError;
        if (report != null) showReport(report);
        h.postDelayed(() -> { minDone = true; go(false); }, 1500);
        h.postDelayed(() -> go(true), 7000);
    }
    private void showReport(final String text) {
        blocked = true;
        new AlertDialog.Builder(this)
            .setTitle("Error report (send this to the developer)")
            .setMessage(text)
            .setPositiveButton("Copy", (d, w) -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("TG EditBox error", text));
                Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Close", null)
            .setOnDismissListener(d -> { blocked = false; go(true); })
            .show();
    }
    @Override public void onAuth(int s) { go(false); }
    private void go(boolean force) {
        if (went || blocked || (!minDone && !force)) return;
        int s = TdManager.get().state();
        if (s == TdManager.S_INIT && !force) return;
        went = true;
        startActivity(new Intent(this, s == TdManager.S_READY ? MainActivity.class : LoginActivity.class));
        finish();
    }
    @Override protected void onDestroy() { TdManager.get().removeAuth(this); h.removeCallbacksAndMessages(null); super.onDestroy(); }
}
