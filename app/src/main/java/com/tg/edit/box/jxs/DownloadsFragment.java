package com.tg.edit.box.jxs;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable refresh = () -> {
        if (adapter != null) { adapter.notifyDataSetChanged(); empty.setVisibility(DownloadStore.tasks.isEmpty() ? View.VISIBLE : View.GONE); }
    };

    static class VH extends RecyclerView.ViewHolder {
        TextView name, status; ProgressBar pb;
        VH(View v) { super(v); name = v.findViewById(R.id.name); status = v.findViewById(R.id.status); pb = v.findViewById(R.id.pb); }
    }

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle b) {
        View v = i.inflate(R.layout.fragment_downloads, c, false);
        empty = v.findViewById(R.id.empty);
        RecyclerView rv = v.findViewById(R.id.list);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new RecyclerView.Adapter<VH>() {
            @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
                return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_download, p, false));
            }
            @Override public void onBindViewHolder(@NonNull VH vh, int pos) {
                DownloadStore.Task t = DownloadStore.tasks.get(pos);
                vh.name.setText(t.item.name);
                vh.pb.setProgress(t.progress);
                String s = t.state == 0 ? "Downloading " + t.progress + "%" : t.state == 1 ? "Saving..." :
                    t.state == 2 ? "Saved to " + t.target : "Failed: " + t.error;
                vh.status.setText(s);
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
