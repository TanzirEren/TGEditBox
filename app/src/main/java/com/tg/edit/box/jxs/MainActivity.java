package com.tg.edit.box.jxs;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

public class MainActivity extends BaseActivity implements TdManager.AuthListener {
    private final Fragment[] fr = new Fragment[3];
    private final int[] ids = {R.id.nav_chats, R.id.nav_dl, R.id.nav_set};
    private int cur = -1;
    private static int lastTab = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(null);
        setContentView(R.layout.activity_main);
        for (int i = 0; i < 3; i++) {
            final int k = i;
            findViewById(ids[i]).setOnClickListener(v -> show(k));
            Anim.press(findViewById(ids[i]));
        }
        show(lastTab);
        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
        TdManager.get().addAuth(this);
    }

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
            ImageView iv = findViewById(ids[k]).findViewById(k == 0 ? R.id.nav_chats_i : k == 1 ? R.id.nav_dl_i : R.id.nav_set_i);
            TextView tv = findViewById(ids[k]).findViewById(k == 0 ? R.id.nav_chats_t : k == 1 ? R.id.nav_dl_t : R.id.nav_set_t);
            iv.setColorFilter(UI.attr(this, on ? R.attr.appAccent : R.attr.appDim));
            tv.setTextColor(UI.attr(this, on ? R.attr.appText : R.attr.appDim));
            if (on) Anim.bounce(iv);
        }
    }

    @Override public void onAuth(int s) {
        if (s != TdManager.S_READY && s != TdManager.S_INIT) { startActivity(new Intent(this, LoginActivity.class)); finish(); }
    }
    @Override protected void onDestroy() { TdManager.get().removeAuth(this); super.onDestroy(); }
}
