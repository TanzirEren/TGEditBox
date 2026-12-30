package com.tg.edit.box.jxs;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Animatable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

public class MainActivity extends BaseActivity implements TdManager.AuthListener {
    private final Fragment[] fr = new Fragment[3];
    private final int[] ids = {R.id.nav_chats, R.id.nav_dl, R.id.nav_set};
    private final int[] iconIds = {R.id.nav_chats_i, R.id.nav_dl_i, R.id.nav_set_i};
    private final int[] dotIds = {R.id.nav_chats_dot, R.id.nav_dl_dot, R.id.nav_set_dot};
    private final int[] icons = {R.drawable.ic_chats, R.drawable.ic_download, R.drawable.ic_settings};
    private final int[] avds = {R.drawable.avd_chats, R.drawable.avd_download, R.drawable.avd_settings};
    private int cur = -1;
    private static int lastTab = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(null);
        setContentView(R.layout.activity_main);
        ((NeuLayout) findViewById(R.id.dock)).setStrong(true);
        for (int i = 0; i < 3; i++) {
            final int k = i;
            findViewById(ids[i]).setOnClickListener(v -> { v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP); show(k); });
            Anim.press(findViewById(ids[i]));
        }
        show(lastTab);
        View dock = findViewById(R.id.dock);
        dock.setTranslationY(UI.dp(this, 90)); dock.setAlpha(0f);
        dock.animate().translationY(0f).alpha(1f).setStartDelay(150).setDuration(520).setInterpolator(new OvershootInterpolator(1.1f)).start();
        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
        TdManager.get().addAuth(this);
        DownloadStore.add(awake);
    }

    private final DownloadStore.Listener awake = () -> {
        boolean busy = false;
        for (DownloadStore.Task t : DownloadStore.tasks) busy |= t.state == DownloadStore.S_DL || t.state == DownloadStore.S_SAVE;
        if (busy) getWindow().addFlags(128); else getWindow().clearFlags(128);
    };

    private void show(int i) {
        if (i == cur) return;
        FragmentTransaction t = getSupportFragmentManager().beginTransaction().setCustomAnimations(R.anim.fade_in, R.anim.fade_out);
        if (fr[i] == null) {
            fr[i] = i == 0 ? new ChatsFragment() : i == 1 ? new DownloadsFragment() : new SettingsFragment();
            t.add(R.id.container, fr[i]);
        }
        for (int k = 0; k < 3; k++) if (fr[k] != null) { if (k == i) t.show(fr[k]); else t.hide(fr[k]); }
        t.commit();
        cur = i; lastTab = i;
        for (int k = 0; k < 3; k++) {
            boolean on = k == i;
            ImageView iv = findViewById(iconIds[k]);
            iv.setImageResource(on ? avds[k] : icons[k]);
            iv.setColorFilter(UI.attr(this, on ? R.attr.appAccent : R.attr.appDim));
            if (on && iv.getDrawable() instanceof Animatable) ((Animatable) iv.getDrawable()).start();
            iv.animate().scaleX(on ? 1.2f : 1f).scaleY(on ? 1.2f : 1f).translationY(on ? -UI.dp(this, 2) : 0f)
                .setDuration(240).setInterpolator(new OvershootInterpolator()).start();
            View dot = findViewById(dotIds[k]);
            dot.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
            if (on) Anim.bounce(dot);
        }
    }

    @Override public void onAuth(int s) {
        if (s != TdManager.S_READY && s != TdManager.S_INIT) { startActivity(new Intent(this, LoginActivity.class)); finish(); }
    }
    @Override protected void onDestroy() { TdManager.get().removeAuth(this); DownloadStore.remove(awake); super.onDestroy(); }
}
