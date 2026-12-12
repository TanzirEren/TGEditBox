package com.tg.edit.box.jxs;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import org.drinkless.tdlib.TdApi;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.VH> {
    public interface Click { void on(TdApi.Chat c); }
    private final List<TdApi.Chat> all = new ArrayList<>(), shown = new ArrayList<>();
    private final Click click;
    private int last = -1;
    public ChatAdapter(Click c) { click = c; }

    public void setData(List<TdApi.Chat> l) { all.clear(); all.addAll(l); filter(""); }
    public void filter(String q) {
        q = q.toLowerCase().trim(); shown.clear();
        for (TdApi.Chat c : all) if (q.isEmpty() || c.title.toLowerCase().contains(q)) shown.add(c);
        last = -1; notifyDataSetChanged();
    }
    public int count() { return shown.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView avatar; TextView title, sub;
        VH(View v) { super(v); avatar = v.findViewById(R.id.avatar); title = v.findViewById(R.id.title); sub = v.findViewById(R.id.sub); Anim.press(v); }
    }
    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_chat, p, false));
    }
    @Override public void onBindViewHolder(@NonNull final VH h, int pos) {
        final TdApi.Chat c = shown.get(pos);
        boolean saved = c.type instanceof TdApi.ChatTypePrivate;
        h.title.setText(saved ? "Saved Messages" : c.title);
        String kind = saved ? "Your saved assets"
            : c.type instanceof TdApi.ChatTypeSupergroup && ((TdApi.ChatTypeSupergroup) c.type).isChannel ? "Channel" : "Group";
        h.sub.setText(kind);
        h.avatar.setTag(c.id);
        h.avatar.setImageResource(R.drawable.ic_chats);
        h.avatar.setColorFilter(UI.attr(h.itemView.getContext(), R.attr.appDim));
        if (c.photo != null && !saved) {
            final long id = c.id;
            TdManager.get().fetch(c.photo.small.id, 2, f -> {
                boolean done = f.local.isDownloadingCompleted;
                if (done && Long.valueOf(id).equals(h.avatar.getTag())) {
                    h.avatar.clearColorFilter(); h.avatar.setPadding(0, 0, 0, 0);
                    Glide.with(h.avatar).load(new File(f.local.path)).circleCrop().into(h.avatar);
                }
                return done;
            });
        }
        h.itemView.setOnClickListener(v -> click.on(c));
        if (pos > last) { Anim.popIn(h.itemView, Math.min(pos * 30L, 300)); last = pos; }
    }
    @Override public int getItemCount() { return shown.size(); }
}
