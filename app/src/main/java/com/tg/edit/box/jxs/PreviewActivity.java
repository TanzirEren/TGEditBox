package com.tg.edit.box.jxs;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.content.FileProvider;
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
    private int idx, token;
    private String curPath;
    private TextView title, info, cap, fav, pct, nopreview;
    private ProgressBar pb;
    private View wait;
    private ImageView image;
    private PlayerView pv;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_preview);
        idx = getIntent().getIntExtra("idx", -1);
        if (idx < 0 || idx >= Session.items.size()) { finish(); return; }
        title = findViewById(R.id.title); info = findViewById(R.id.info); cap = findViewById(R.id.cap);
        fav = findViewById(R.id.fav); pct = findViewById(R.id.pct); nopreview = findViewById(R.id.nopreview);
        pb = findViewById(R.id.pb); wait = findViewById(R.id.wait); image = findViewById(R.id.image); pv = findViewById(R.id.player);
        if (Prefs.bool("keepOn", true)) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        View back = findViewById(R.id.back); Anim.press(back); back.setOnClickListener(v -> finish());
        View dl = findViewById(R.id.dl); Anim.press(dl); dl.setOnClickListener(v -> DownloadHelper.download(this, a));
        View share = findViewById(R.id.share); Anim.press(share); share.setOnClickListener(v -> share());
        View prev = findViewById(R.id.prev), next = findViewById(R.id.next);
        Anim.press(prev); Anim.press(next);
        prev.setOnClickListener(v -> step(-1));
        next.setOnClickListener(v -> step(1));
        Anim.press(fav);
        fav.setOnClickListener(v -> {
            Set<String> fs = Prefs.favs();
            if (!fs.remove(a.key())) fs.add(a.key());
            Prefs.setFavs(fs);
            updateFav();
        });
        load(idx);
    }

    private void step(int d) {
        int n = idx + d;
        if (n < 0 || n >= Session.items.size()) { Toast.makeText(this, d < 0 ? "This is the first item" : "No more items loaded", Toast.LENGTH_SHORT).show(); return; }
        load(n);
    }

    private void updateFav() { fav.setText(Prefs.favs().contains(a.key()) ? "\u2605" : "\u2606"); }

    private void load(int i) {
        token++;
        final int tok = token;
        releasePlayer();
        idx = i; a = Session.items.get(i); curPath = null;
        title.setText(a.name);
        info.setText(UI.size(a.size) + (a.forwarded ? "  \u2022  forwarded" : "") + "  \u2022  " + (i + 1) + "/" + Session.items.size());
        cap.setText(a.caption);
        updateFav();
        image.setVisibility(View.GONE); pv.setVisibility(View.GONE); nopreview.setVisibility(View.GONE);
        wait.setVisibility(View.VISIBLE); pb.setProgress(0); pct.setText("Loading preview...");
        final int kind = a.previewKind();
        if (kind == 0) { wait.setVisibility(View.GONE); nopreview.setVisibility(View.VISIBLE); return; }
        TdManager.get().fetch(a.fileId, 32, new TdManager.FileListener() {
            @Override public boolean onFile(TdApi.File f) {
                if (tok != token || isFinishing() || isDestroyed()) return true;
                long total = Math.max(f.size, f.expectedSize);
                if (total > 0) { int p = (int) Math.min(100, f.local.downloadedSize * 100 / total); pb.setProgress(p); pct.setText(p + "%"); }
                if (!f.local.isDownloadingCompleted) return false;
                curPath = f.local.path;
                wait.setVisibility(View.GONE);
                play(kind, curPath);
                return true;
            }
            @Override public void onError(String e) { if (tok == token) pct.setText("Failed: " + e); }
        });
    }

    private void play(int kind, String path) {
        if (kind == 1) {
            image.setVisibility(View.VISIBLE);
            Glide.with(this).load(new File(path)).into(image);
            Anim.popIn(image, 0);
            return;
        }
        pv.setVisibility(View.VISIBLE);
        player = new ExoPlayer.Builder(this).build();
        pv.setPlayer(player);
        if (kind == 3) pv.setControllerShowTimeoutMs(0);
        player.setMediaItem(androidx.media3.common.MediaItem.fromUri(Uri.fromFile(new File(path))));
        if (a.type == Asset.MOTION) player.setRepeatMode(Player.REPEAT_MODE_ALL);
        player.prepare();
        player.setPlayWhenReady(Prefs.bool("autoplay", true));
    }

    private void share() {
        if (curPath == null) { Toast.makeText(this, "Wait for the preview to load first", Toast.LENGTH_SHORT).show(); return; }
        try {
            Uri u = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", new File(curPath));
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(DownloadStore.mimeOf(a.name));
            i.putExtra(Intent.EXTRA_STREAM, u);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Open in editor / share"));
        } catch (Exception e) {
            Toast.makeText(this, "Cannot share: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void releasePlayer() { if (player != null) { player.release(); player = null; } }
    @Override protected void onStop() { super.onStop(); if (player != null) player.pause(); }
    @Override protected void onDestroy() { releasePlayer(); super.onDestroy(); }
}
