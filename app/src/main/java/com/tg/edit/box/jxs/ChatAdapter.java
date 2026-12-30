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
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.VH> {
    public interface Click { void on(TdApi.Chat c); void longOn(TdApi.Chat c); }
    public static final String[] FILTERS = {"All", "Pinned", "Channels", "Groups", "Mine", "Public", "Private"};
    private final List<TdApi.Chat> all = new ArrayList<>(), shown = new ArrayList<>();
    private final Click click;
    private Set<String> pins = Prefs.pins();
    private String query = "";
    private int filter, last = -1;
    public ChatAdapter(Click c) { click = c; }

    public static String name(TdApi.Chat c) { return c.type instanceof TdApi.ChatTypePrivate ? "Saved Messages" : c.title; }
    public boolean isPinned(TdApi.Chat c) { return pins.contains(String.valueOf(c.id)); }

    public void setData(List<TdApi.Chat> l) { all.clear(); all.addAll(l); rebuild(); }
    public void setFilter(int f) { filter = f; rebuild(); }
    public void setQuery(String q) { query = q == null ? "" : q; rebuild(); }

    public void rebuild() {
        pins = Prefs.pins();
        String q = query.toLowerCase().trim();
        shown.clear();
        for (TdApi.Chat c : all) {
            if (!q.isEmpty() && !name(c).toLowerCase().contains(q)) continue;
            if (matches(c)) shown.add(c);
        }
        if (Prefs.bool("az", false)) Collections.sort(shown, (a, b) -> name(a).compareToIgnoreCase(name(b)));
        Collections.sort(shown, (a, b) -> Boolean.compare(isPinned(b), isPinned(a)));
        last = -1;
        notifyDataSetChanged();
    }

    private boolean matches(TdApi.Chat c) {
        Integer meta = TdManager.META.get(c.id);
        int m = meta == null ? 0 : meta;
        switch (filter) {
            case 1: return isPinned(c);
            case 2: return (m & TdManager.F_CHANNEL) != 0;
            case 3: return (m & TdManager.F_GROUP) != 0;
            case 4: return (m & TdManager.F_MINE) != 0;
            case 5: return (m & TdManager.F_PUBLIC) != 0;
            case 6: return meta != null && (m & (TdManager.F_CHANNEL | TdManager.F_GROUP)) != 0 && (m & TdManager.F_PUBLIC) == 0;
            default: return true;
        }
    }

    public int count() { return shown.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView avatar, pin; TextView title, sub;
        VH(View v) {
            super(v);
            avatar = v.findViewById(R.id.avatar); pin = v.findViewById(R.id.pin);
            title = v.findViewById(R.id.title); sub = v.findViewById(R.id.sub);
            Anim.press(v);
        }
    }
    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_chat, p, false));
    }

    private String subtitle(TdApi.Chat c) {
        if (c.type instanceof TdApi.ChatTypePrivate) return "Your saved assets";
        Integer meta = TdManager.META.get(c.id);
        StringBuilder sb = new StringBuilder();
        boolean channel = c.type instanceof TdApi.ChatTypeSupergroup && ((TdApi.ChatTypeSupergroup) c.type).isChannel;
        sb.append(channel ? "Channel" : "Group");
        if (meta != null) {
            sb.append((meta & TdManager.F_PUBLIC) != 0 ? "  \u2022  Public" : "  \u2022  Private");
            if ((meta & TdManager.F_OWNER) != 0) sb.append("  \u2022  Owner");
            else if ((meta & TdManager.F_MINE) != 0) sb.append("  \u2022  Admin");
        }
        return sb.toString();
    }

    @Override public void onBindViewHolder(@NonNull final VH h, int pos) {
        final TdApi.Chat c = shown.get(pos);
        boolean saved = c.type instanceof TdApi.ChatTypePrivate;
        h.title.setText(name(c));
        h.sub.setText((c.unreadCount > 0 ? c.unreadCount + " new  \u2022  " : "") + subtitle(c));
        h.pin.setVisibility(isPinned(c) ? View.VISIBLE : View.GONE);
        h.avatar.setTag(c.id);
        h.avatar.setImageTintList(null);
        Glide.with(h.avatar).clear(h.avatar);
        h.avatar.setImageResource(R.drawable.ic_chats);
        h.avatar.setPadding(UI.dp(h.avatar.getContext(), 11), UI.dp(h.avatar.getContext(), 11), UI.dp(h.avatar.getContext(), 11), UI.dp(h.avatar.getContext(), 11));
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
        h.itemView.setOnLongClickListener(v -> { click.longOn(c); return true; });
        if (pos > last) { Anim.popIn(h.itemView, Math.min(pos * 30L, 300)); last = pos; }
    }
    @Override public int getItemCount() { return shown.size(); }
}
