package com.tg.edit.box.jxs;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class DownloadsFragment extends Fragment implements DownloadStore.Listener {
    private RecyclerView.Adapter<VH> adapter;
    private View empty;
    private TextView summary;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable refresh = () -> {
        if (adapter == null) return;
        adapter.notifyDataSetChanged();
        empty.setVisibility(DownloadStore.tasks.isEmpty() ? View.VISIBLE : View.GONE);
        int run = 0, q = 0, done = 0;
        for (DownloadStore.Task t : DownloadStore.tasks) {
            if (t.state == DownloadStore.S_DL || t.state == DownloadStore.S_SAVE) run++;
            else if (t.state == DownloadStore.S_QUEUED) q++;
            else if (t.state == DownloadStore.S_DONE) done++;
        }
        summary.setText(run + " running  \u2022  " + q + " queued  \u2022  " + done + " done");
    };

    static class VH extends RecyclerView.ViewHolder {
        TextView name, status, act, cancel; ProgressBar pb;
        VH(View v) {
            super(v);
            name = v.findViewById(R.id.name); status = v.findViewById(R.id.status);
            pb = v.findViewById(R.id.pb); act = v.findViewById(R.id.act); cancel = v.findViewById(R.id.cancel);
        }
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
                    case DownloadStore.S_DONE: s = "Saved to " + t.target; break;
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
            }
            @Override public int getItemCount() { return DownloadStore.tasks.size(); }
        };
        rv.setAdapter(adapter);
        refresh.run();
        return v;
    }
    @Override public void onStart() { super.onStart(); DownloadStore.add(this); refresh.run(); }
    @Override public void onStop() { super.onStop(); DownloadStore.remove(this); }
    @Override public void onChanged() { h.removeCallbacks(refresh); h.postDelayed(refresh, 150); }
}
