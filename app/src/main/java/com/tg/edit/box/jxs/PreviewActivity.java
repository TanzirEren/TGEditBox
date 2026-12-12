package com.tg.edit.box.jxs;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import com.bumptech.glide.Glide;
import org.drinkless.tdlib.TdApi;
import java.io.File;
import java.util.Set;

public class PreviewActivity extends BaseActivity {
    private ExoPlayer player;
    private Asset a;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_preview);
        int idx = getIntent().getIntExtra("idx", -1);
        if (idx < 0 || idx >= Session.items.size()) { finish(); return; }
        a = Session.items.get(idx);
        ((TextView) findViewById(R.id.title)).setText(a.name);
        ((TextView) findViewById(R.id.info)).setText(UI.size(a.size) + (a.forwarded ? "  •  forwarded" : ""));
        ((TextView) findViewById(R.id.cap)).setText(a.caption);
        View back = findViewById(R.id.back); Anim.press(back); back.setOnClickListener(v -> finish());
        View dl = findViewById(R.id.dl); Anim.press(dl); dl.setOnClickListener(v -> DownloadHelper.download(this, a));

        final TextView fav = findViewById(R.id.fav);
        fav.setText(Prefs.favs().contains(a.key()) ? "\u2605" : "\u2606");
        Anim.press(fav);
        fav.setOnClickListener(v -> {
            Set<String> fs = Prefs.favs();
            if (!fs.remove(a.key())) fs.add(a.key());
            Prefs.setFavs(fs);
            fav.setText(fs.contains(a.key()) ? "\u2605" : "\u2606");
        });

        final int kind = a.previewKind();
        final View wait = findViewById(R.id.wait);
        if (kind == 0) { wait.setVisibility(View.GONE); findViewById(R.id.nopreview).setVisibility(View.VISIBLE); return; }
        final ProgressBar pb = findViewById(R.id.pb);
        final TextView pct = findViewById(R.id.pct);
        TdManager.get().fetch(a.fileId, 32, new TdManager.FileListener() {
            @Override public boolean onFile(TdApi.File f) {
                if (isFinishing() || isDestroyed()) return true;
                long total = Math.max(f.size, f.expectedSize);
                if (total > 0) { int p = (int) Math.min(100, f.local.downloadedSize * 100 / total); pb.setProgress(p); pct.setText(p + "%"); }
                if (!f.local.isDownloadingCompleted) return false;
                wait.setVisibility(View.GONE);
                play(kind, f.local.path);
                return true;
            }
            @Override public void onError(String e) { pct.setText("Failed: " + e); }
        });
    }

    private void play(int kind, String path) {
        if (kind == 1) {
            ImageView iv = findViewById(R.id.image);
            iv.setVisibility(View.VISIBLE);
            Glide.with(this).load(new File(path)).into(iv);
            Anim.popIn(iv, 0);
            return;
        }
        PlayerView pv = findViewById(R.id.player);
        pv.setVisibility(View.VISIBLE);
        player = new ExoPlayer.Builder(this).build();
        pv.setPlayer(player);
        if (kind == 3) pv.setControllerShowTimeoutMs(0);
        player.setMediaItem(androidx.media3.common.MediaItem.fromUri(Uri.fromFile(new File(path))));
        if (a.type == Asset.MOTION) player.setRepeatMode(Player.REPEAT_MODE_ALL);
        player.prepare();
        player.setPlayWhenReady(true);
    }

    @Override protected void onStop() { super.onStop(); if (player != null) player.pause(); }
    @Override protected void onDestroy() { if (player != null) { player.release(); player = null; } super.onDestroy(); }
}
