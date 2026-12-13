package com.tg.edit.box.jxs;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class DownloadsFragment extends Fragment implements DownloadStore.Listener {
    private RecyclerView.Adapter<VH> adapter;
    private View empty;
    private TextView summary;
    private long lastBytes;
    private float speed;
    private final Handler h = new Handler(Looper.getMainLooper());

    private final Runnable refresh = () -> {
        if (adapter == null) return;
        adapter.notifyDataSetChanged();
        empty.setVisibility(DownloadStore.tasks.isEmpty() ? View.VISIBLE : View.GONE);
        int run = 0, q = 0, done = 0;
        double remaining = 0;
        for (DownloadStore.Task t : DownloadStore.tasks) {
            if (t.state == DownloadStore.S_DL || t.state == DownloadStore.S_SAVE) run++;
            else if (t.state == DownloadStore.S_QUEUED) q++;
            else if (t.state == DownloadStore.S_DONE) done++;
            if (t.state == DownloadStore.S_DL || t.state == DownloadStore.S_QUEUED)
                remaining += t.item.size * (100 - t.progress) / 100.0;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(run).append(" running  \u2022  ").append(q).append(" queued  \u2022  ").append(done).append(" done");
        if (DownloadStore.waitingWifi) sb.append("\nWaiting for Wi-Fi...");
        else if (speed > 2048) {
            sb.append("\n").append(UI.size((long) speed)).append("/s");
            long eta = (long) (remaining / speed);
            if (remaining > 0 && eta > 0) sb.append("  \u2022  ETA ").append(eta >= 3600 ? (eta / 3600) + "h " + (eta % 3600 / 60) + "m" : eta >= 60 ? (eta / 60) + "m " + (eta % 60) + "s" : eta + "s");
        }
        summary.setText(sb.toString());
    };

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long now = DownloadStore.bytes;
            long d = Math.max(0, now - lastBytes);
            lastBytes = now;
            speed = speed * 0.5f + d * 0.5f;
            refresh.run();
            h.postDelayed(this, 1000);
        }
    };

    static class VH extends RecyclerView.ViewHolder {
        TextView name, status, act, cancel; ProgressBar pb;
        VH(View v) {
            super(v);
            name = v.findViewById(R.id.name); status = v.findViewById(R.id.status);
            pb = v.findViewById(R.id.pb); act = v.findViewById(R.id.act); cancel = v.findViewById(R.id.cancel);
        }
    }

    private void open(DownloadStore.Task t) {
        if (t.state != DownloadStore.S_DONE) return;
        if (t.saved == null) { Toast.makeText(getContext(), "Saved to " + t.target, Toast.LENGTH_SHORT).show(); return; }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(t.saved, DownloadStore.mimeOf(t.item.name));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Open with"));
        } catch (Exception e) { Toast.makeText(getContext(), "No app can open this file", Toast.LENGTH_SHORT).show(); }
    }

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle b) {
        View v = i.inflate(R.layout.fragment_downloads, c, false);
        empty = v.findViewById(R.id.empty);
        summary = v.findViewById(R.id.summary);
        LinearLayout acts = v.findViewById(R.id.acts);
        NeuLayout p = UI.chip(requireContext(), "Pause all");
        NeuLayout r = UI.chip(requireContext(), "Resume all");
        NeuLayout d = UI.chip(requireContext(), "Clear done");
        p.setOnClickListener(x -> DownloadStore.pauseAll());
        r.setOnClickListener(x -> DownloadStore.resumeAll());
        d.setOnClickListener(x -> DownloadStore.clearFinished());
        acts.addView(p); acts.addView(r); acts.addView(d);

        RecyclerView rv = v.findViewById(R.id.list);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new RecyclerView.Adapter<VH>() {
            @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup parent, int t) {
                VH vh = new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_download, parent, false));
                Anim.press(vh.act); Anim.press(vh.cancel);
                return vh;
            }
            @Override public void onBindViewHolder(@NonNull final VH vh, int pos) {
                final DownloadStore.Task t = DownloadStore.tasks.get(pos);
                vh.name.setText(t.item.name);
                vh.pb.setProgress(t.progress);
                String s, a = "";
                switch (t.state) {
                    case DownloadStore.S_DL: s = "Downloading " + t.progress + "%"; a = "Pause"; break;
                    case DownloadStore.S_QUEUED: s = "Queued"; a = "Pause"; break;
                    case DownloadStore.S_PAUSED: s = "Paused " + t.progress + "%"; a = "Resume"; break;
                    case DownloadStore.S_SAVE: s = "Saving..."; break;
                    case DownloadStore.S_DONE: s = "Saved to " + t.target + "  \u2022  tap to open"; break;
                    default: s = "Failed: " + t.error; a = "Retry";
                }
                vh.status.setText(s);
                vh.act.setText(a);
                vh.act.setVisibility(a.isEmpty() ? View.GONE : View.VISIBLE);
                vh.act.setOnClickListener(x -> {
                    if (t.state == DownloadStore.S_DL || t.state == DownloadStore.S_QUEUED) DownloadStore.pause(t);
                    else DownloadStore.resume(t);
                });
                vh.cancel.setOnClickListener(x -> DownloadStore.cancel(t));
                vh.itemView.setOnClickListener(x -> open(t));
            }
            @Override public int getItemCount() { return DownloadStore.tasks.size(); }
        };
        rv.setAdapter(adapter);
        refresh.run();
        return v;
    }
    @Override public void onStart() {
        super.onStart();
        DownloadStore.add(this);
        lastBytes = DownloadStore.bytes; speed = 0;
        h.post(tick);
    }
    @Override public void onStop() { super.onStop(); DownloadStore.remove(this); h.removeCallbacks(tick); }
    @Override public void onChanged() { h.removeCallbacks(refresh); h.postDelayed(refresh, 150); }
}
