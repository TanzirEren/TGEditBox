package com.tg.edit.box.jxs;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.io.File;
import java.util.List;

public class MediaAdapter extends RecyclerView.Adapter<MediaAdapter.VH> {
    public interface Click { void tap(int pos); void longTap(int pos); void download(Asset a); }
    private final List<Asset> items;
    private final Click click;
    private int cell, last = -1;
    public MediaAdapter(Context c, List<Asset> items, int columns, Click click) {
        this.items = items; this.click = click;
        int w = c.getResources().getDisplayMetrics().widthPixels;
        cell = (w - UI.dp(c, 16) - columns * UI.dp(c, 8)) / columns;
    }
    public void reset() { last = -1; }

    static class VH extends RecyclerView.ViewHolder {
        FrameLayout frame; ImageView thumb, type, dl, check; View dim; TextView fwd, meta, name;
        VH(View v) {
            super(v);
            frame = v.findViewById(R.id.frame); thumb = v.findViewById(R.id.thumb); type = v.findViewById(R.id.type);
            dl = v.findViewById(R.id.dl); fwd = v.findViewById(R.id.fwd); meta = v.findViewById(R.id.meta); name = v.findViewById(R.id.name);
            dim = v.findViewById(R.id.dim); check = v.findViewById(R.id.check);
        }
    }
    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        VH h = new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_media, p, false));
        h.frame.getLayoutParams().width = cell; h.frame.getLayoutParams().height = cell;
        h.name.getLayoutParams().width = cell;
        Anim.press(h.frame); Anim.press(h.dl);
        return h;
    }

    private void bindSel(VH h, Asset a, boolean animate) {
        h.dim.setVisibility(a.selected ? View.VISIBLE : View.GONE);
        h.check.setVisibility(a.selected ? View.VISIBLE : View.GONE);
        if (a.selected && animate) Anim.bounce(h.check);
    }

    @Override public void onBindViewHolder(@NonNull VH h, int pos, @NonNull List<Object> payloads) {
        if (!payloads.isEmpty()) { bindSel(h, items.get(pos), true); return; }
        super.onBindViewHolder(h, pos, payloads);
    }

    @Override public void onBindViewHolder(@NonNull final VH h, int pos) {
        final Asset a = items.get(pos);
        bindSel(h, a, false);
        h.name.setText(a.name);
        h.name.setVisibility(Prefs.bool("names", true) ? View.VISIBLE : View.GONE);
        h.type.setImageResource(a.icon());
        h.fwd.setVisibility(a.forwarded ? View.VISIBLE : View.GONE);
        String m = a.duration > 0 ? String.format("%d:%02d", a.duration / 60, a.duration % 60) : UI.size(a.size);
        h.meta.setText(m); h.meta.setVisibility(m.isEmpty() ? View.GONE : View.VISIBLE);
        h.thumb.setTag(a);
        Context c = h.thumb.getContext();
        h.thumb.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int pad = UI.dp(c, 26);
        h.thumb.setPadding(pad, pad, pad, pad);
        h.thumb.setImageResource(a.icon());
        h.thumb.setColorFilter(UI.attr(c, R.attr.appLight));
        if (a.thumbFileId != 0) {
            TdManager.get().fetch(a.thumbFileId, 1, f -> {
                boolean done = f.local.isDownloadingCompleted;
                if (done && h.thumb.getTag() == a) {
                    h.thumb.clearColorFilter(); h.thumb.setPadding(0, 0, 0, 0);
                    h.thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    Glide.with(h.thumb).load(new File(f.local.path)).centerCrop().into(h.thumb);
                }
                return done;
            });
        }
        h.frame.setOnClickListener(v -> click.tap(h.getBindingAdapterPosition()));
        h.frame.setOnLongClickListener(v -> { click.longTap(h.getBindingAdapterPosition()); return true; });
        h.dl.setOnClickListener(v -> click.download(a));
        if (pos > last) { Anim.popIn(h.itemView, Math.min((pos % 12) * 25L, 250)); last = pos; }
    }
    @Override public int getItemCount() { return items.size(); }
}
