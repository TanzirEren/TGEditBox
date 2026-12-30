package com.tg.edit.box.jxs;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.drinkless.tdlib.TdApi;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public class ChannelActivity extends BaseActivity {
    private static final String[] CATS = {"All", "Video", "Audio", "Photo", "Files", "Motion", "\u2605 Favs"};
    private static final String[] SORTS = {"Newest first", "Oldest first", "Largest first", "Name A-Z"};
    private long chatId, fromId;
    private int cat, gen, sort, anchor = -1, rangeStart = -1;
    private boolean loading, end, loadAll, rangeMode;
    private Runnable afterAll;
    private String query = "";
    private String chatTitle = "";
    private final List<Asset> items = new ArrayList<>();
    private MediaAdapter adapter;
    private View progress, empty, selBar;
    private TextView selCount;
    private EditText searchBox;
    private final List<NeuLayout> chips = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_channel);
        chatId = getIntent().getLongExtra("chatId", 0);
        chatTitle = getIntent().getStringExtra("title");
        if (chatTitle == null) chatTitle = "";
        ((TextView) findViewById(R.id.title)).setText(chatTitle);
        progress = findViewById(R.id.progress); empty = findViewById(R.id.empty);
        View back = findViewById(R.id.back); Anim.press(back); back.setOnClickListener(v -> onBackPressed());

        searchBox = findViewById(R.id.searchBox);
        View bs = findViewById(R.id.btnSearch); Anim.press(bs);
        bs.setOnClickListener(v -> {
            if (searchBox.getVisibility() == View.VISIBLE) {
                searchBox.setVisibility(View.GONE); hideKb();
                if (!query.isEmpty()) { query = ""; searchBox.setText(""); select(cat); }
            } else {
                searchBox.setVisibility(View.VISIBLE); Anim.popIn(searchBox, 0);
                searchBox.requestFocus();
                ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).showSoftInput(searchBox, 0);
            }
        });
        searchBox.setOnEditorActionListener((v, id, e) -> {
            query = searchBox.getText().toString().trim(); hideKb(); select(cat); return true;
        });
        View bso = findViewById(R.id.btnSort); Anim.press(bso);
        bso.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Sort").setItems(SORTS, (d, w) -> {
            sort = w; anchor = -1; applySort(); adapter.notifyDataSetChanged();
        }).show());

        LinearLayout cats = findViewById(R.id.cats);
        for (int i = 0; i < CATS.length; i++) {
            final int k = i;
            NeuLayout c = UI.chip(this, CATS[i]);
            c.setOnClickListener(v -> select(k));
            cats.addView(c); chips.add(c);
        }

        selBar = findViewById(R.id.selBar);
        selCount = findViewById(R.id.selCount);
        View menu = findViewById(R.id.btnMenu), dl = findViewById(R.id.btnDl), close = findViewById(R.id.btnClose);
        Anim.press(menu); Anim.press(dl); Anim.press(close);
        menu.setOnClickListener(v -> showMenu());
        dl.setOnClickListener(v -> downloadSelected());
        close.setOnClickListener(v -> clearSelection());

        Session.items = items;
        adapter = new MediaAdapter(this, items, Prefs.columns(), new MediaAdapter.Click() {
            @Override public void tap(int pos) { onTap(pos); }
            @Override public void longTap(int pos) { onLongTap(pos); }
            @Override public void download(Asset a) { DownloadHelper.download(ChannelActivity.this, a); }
        });
        final RecyclerView rv = findViewById(R.id.grid);
        rv.setLayoutManager(new GridLayoutManager(this, Prefs.columns()));
        rv.setAdapter(adapter);
        rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(RecyclerView r, int dx, int dy) { if (!r.canScrollVertically(1)) loadMore(); }
        });
        sort = Prefs.defSort();
        select(0);
    }

    private void hideKb() {
        ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(searchBox.getWindowToken(), 0);
    }

    // ---------- loading ----------
    private final Runnable refresh = () -> {
        RecyclerView list = findViewById(R.id.list);
        if (cat != 6 && !loading && !loadAll && !rangeMode && selBar.getVisibility() != View.VISIBLE && (list == null || !list.canScrollVertically(-1))) select(cat);
    };
    private final java.util.function.LongConsumer sync = id -> {
        if (id != chatId) return;
        View v = getWindow().getDecorView(); v.removeCallbacks(refresh); v.postDelayed(refresh, 1500);
    };
    @Override protected void onStart() { super.onStart(); TdManager.get().sync.add(sync); }
    @Override protected void onStop() { TdManager.get().sync.remove(sync); getWindow().getDecorView().removeCallbacks(refresh); super.onStop(); }

    private void select(int c) {
        cat = c; gen++; fromId = 0; end = false; loading = false; loadAll = false; afterAll = null;
        rangeMode = false; anchor = -1;
        int n = items.size(); items.clear(); adapter.notifyItemRangeRemoved(0, n); adapter.reset();
        for (int i = 0; i < chips.size(); i++) UI.chipActive(chips.get(i), i == c);
        empty.setVisibility(View.GONE);
        updateBar();
        if (c == 6) loadFavs(); else loadMore();
    }

    private TdApi.SearchMessagesFilter filter() {
        switch (cat) {
            case 1: return new TdApi.SearchMessagesFilterVideo();
            case 2: return new TdApi.SearchMessagesFilterAudio();
            case 3: return new TdApi.SearchMessagesFilterPhoto();
            case 4: return new TdApi.SearchMessagesFilterDocument();
            case 5: return new TdApi.SearchMessagesFilterAnimation();
            default: return new TdApi.SearchMessagesFilterEmpty();
        }
    }

    private void loadMore() {
        if (loading || end || cat == 6) return;
        loading = true; progress.setVisibility(View.VISIBLE);
        final int myGen = gen;
        TdApi.SearchChatMessages q = new TdApi.SearchChatMessages();
        q.chatId = chatId; q.query = query; q.fromMessageId = fromId; q.offset = 0; q.limit = 50; q.filter = filter();
        TdManager.get().request(q, (r, err) -> {
            if (myGen != gen) return;
            loading = false; progress.setVisibility(View.GONE);
            TdApi.Message[] ms = null;
            if (r instanceof TdApi.FoundChatMessages) {
                TdApi.FoundChatMessages f = (TdApi.FoundChatMessages) r;
                ms = f.messages; fromId = f.nextFromMessageId; if (fromId == 0) end = true;
            } else if (r instanceof TdApi.Messages) {
                ms = ((TdApi.Messages) r).messages;
                if (ms.length > 0) fromId = ms[ms.length - 1].id;
            }
            if (err != null) { end = true; Toast.makeText(this, err, Toast.LENGTH_SHORT).show(); }
            if (ms == null || ms.length == 0) end = true;
            int start = items.size();
            if (ms != null) for (TdApi.Message m : ms) { Asset a = Asset.from(m); if (a != null) { a.chatTitle = chatTitle; items.add(a); } }
            int added = items.size() - start;
            if (added > 0) {
                if (sort == 0) adapter.notifyItemRangeInserted(start, added);
                else { applySort(); adapter.notifyDataSetChanged(); }
            }
            empty.setVisibility(items.isEmpty() && end ? View.VISIBLE : View.GONE);
            if (end && loadAll) {
                loadAll = false; Runnable run = afterAll; afterAll = null;
                if (run != null) run.run();
            } else if (!end && (added < 12 || loadAll)) loadMore();
        });
    }

    private void ensureAllLoaded(Runnable r) {
        if (end) { r.run(); return; }
        loadAll = true; afterAll = r;
        Toast.makeText(this, "Loading all items...", Toast.LENGTH_SHORT).show();
        loadMore();
    }

    private void loadFavs() {
        final int myGen = gen;
        final List<Long> ids = new ArrayList<>();
        for (String k : Prefs.favs()) {
            String[] p = k.split(":");
            try { if (p.length == 2 && Long.parseLong(p[0]) == chatId) ids.add(Long.parseLong(p[1])); } catch (Exception ignored) { }
        }
        end = true;
        if (ids.isEmpty()) { empty.setVisibility(View.VISIBLE); return; }
        progress.setVisibility(View.VISIBLE);
        final Asset[] out = new Asset[ids.size()];
        final AtomicInteger left = new AtomicInteger(ids.size());
        for (int i = 0; i < ids.size(); i++) {
            final int idx = i;
            TdManager.get().send(new TdApi.GetMessage(chatId, ids.get(i)), r -> {
                if (r instanceof TdApi.Message) { out[idx] = Asset.from((TdApi.Message) r); if (out[idx] != null) out[idx].chatTitle = chatTitle; }
                if (left.decrementAndGet() == 0) runOnUiThread(() -> {
                    if (myGen != gen) return;
                    for (Asset a : out) if (a != null) items.add(a);
                    applySort(); adapter.notifyDataSetChanged();
                    progress.setVisibility(View.GONE);
                    empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                });
            });
        }
    }

    private void applySort() {
        Comparator<Asset> c;
        switch (sort) {
            case 1: c = (a, b) -> Long.compare(a.messageId, b.messageId); break;
            case 2: c = (a, b) -> Long.compare(b.size, a.size); break;
            case 3: c = (a, b) -> a.name.compareToIgnoreCase(b.name); break;
            default: c = (a, b) -> Long.compare(b.messageId, a.messageId);
        }
        Collections.sort(items, c);
    }

    // ---------- selection ----------
    private int selCount() { int n = 0; for (Asset a : items) if (a.selected) n++; return n; }

    private void updateBar() {
        int n = selCount();
        boolean show = n > 0 || rangeMode;
        selBar.setVisibility(show ? View.VISIBLE : View.GONE);
        selCount.setText(rangeMode ? "Tap the END item" : n + " selected");
    }

    private void toggle(int pos) {
        Asset a = items.get(pos);
        a.selected = !a.selected;
        if (a.selected) anchor = pos;
        adapter.notifyItemChanged(pos, "sel");
        updateBar();
    }

    private void onTap(int pos) {
        if (pos < 0 || pos >= items.size()) return;
        if (rangeMode) { rangeMode = false; selectRange(rangeStart, pos); return; }
        if (selCount() > 0) toggle(pos);
        else {
            Intent in = new Intent(this, PreviewActivity.class);
            in.putExtra("idx", pos); startActivity(in);
        }
    }

    private void onLongTap(int pos) {
        if (pos < 0 || pos >= items.size()) return;
        if (rangeMode) { rangeMode = false; selectRange(rangeStart, pos); return; }
        toggle(pos);
    }

    private void selectRange(int a, int b) {
        if (a < 0 || b < 0 || items.isEmpty()) { updateBar(); return; }
        int lo = Math.min(a, b), hi = Math.min(Math.max(a, b), items.size() - 1);
        for (int i = lo; i <= hi; i++) items.get(i).selected = true;
        adapter.notifyItemRangeChanged(lo, hi - lo + 1, "sel");
        anchor = b; updateBar();
    }

    private void selectWhere(java.util.function.Predicate<Asset> p) {
        for (Asset a : items) if (p.test(a)) a.selected = true;
        adapter.notifyItemRangeChanged(0, items.size(), "sel");
        updateBar();
    }

    private void clearSelection() {
        for (Asset a : items) a.selected = false;
        adapter.notifyItemRangeChanged(0, items.size(), "sel");
        anchor = -1; rangeMode = false; updateBar();
    }

    private void downloadSelected() {
        List<Asset> list = new ArrayList<>();
        for (Asset a : items) if (a.selected) list.add(a);
        if (list.isEmpty()) { Toast.makeText(this, "Nothing selected", Toast.LENGTH_SHORT).show(); return; }
        DownloadHelper.downloadMany(this, list);
        clearSelection();
    }

    private void ask(String title, int type, final Consumer<String> cb) {
        final EditText et = new EditText(this);
        et.setInputType(type);
        new AlertDialog.Builder(this).setTitle(title).setView(et)
            .setPositiveButton("OK", (d, w) -> cb.accept(et.getText().toString().trim()))
            .setNegativeButton("Cancel", null).show();
    }

    private void showMenu() {
        String[] m = {
            "Select all (whole channel)", "From here to last", "From here to there", "Invert selection",
            "First N items...", "Larger than X MB...", "Name contains...", "Not downloaded yet",
            "Duplicates (same name and size)", "Favorite / unfavorite selected", "Clear selection"};
        new AlertDialog.Builder(this).setTitle("Select").setItems(m, (d, w) -> {
            switch (w) {
                case 0: ensureAllLoaded(() -> selectWhere(a -> true)); break;
                case 1:
                    if (anchor < 0) { toast("Long-press an item first"); break; }
                    ensureAllLoaded(() -> selectRange(anchor, items.size() - 1)); break;
                case 2:
                    if (anchor < 0) { toast("Long-press the START item first"); break; }
                    rangeStart = anchor; rangeMode = true; updateBar();
                    toast("Now tap the END item"); break;
                case 3:
                    for (Asset a : items) a.selected = !a.selected;
                    adapter.notifyItemRangeChanged(0, items.size(), "sel"); updateBar(); break;
                case 4:
                    ask("How many items from the top?", InputType.TYPE_CLASS_NUMBER, s -> {
                        final int n; try { n = Integer.parseInt(s); } catch (Exception e) { return; }
                        ensureAllLoaded(() -> selectRange(0, n - 1));
                    }); break;
                case 5:
                    ask("Minimum size in MB", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, s -> {
                        final double mb; try { mb = Double.parseDouble(s); } catch (Exception e) { return; }
                        ensureAllLoaded(() -> selectWhere(a -> a.size >= mb * 1048576));
                    }); break;
                case 6:
                    ask("File name or caption contains", InputType.TYPE_CLASS_TEXT, s -> {
                        final String q = s.toLowerCase();
                        if (q.isEmpty()) return;
                        ensureAllLoaded(() -> selectWhere(a -> a.name.toLowerCase().contains(q) || a.caption.toLowerCase().contains(q)));
                    }); break;
                case 7: ensureAllLoaded(() -> selectWhere(a -> !DownloadStore.isDone(a))); break;
                case 8: {
                    final java.util.Set<String> seen = new java.util.HashSet<>();
                    ensureAllLoaded(() -> selectWhere(a -> !seen.add(a.name + "|" + a.size)));
                    break;
                }
                case 9: toggleFavs(); break;
                default: clearSelection();
            }
        }).show();
    }

    private void toggleFavs() {
        Set<String> s = Prefs.favs();
        boolean all = true, any = false;
        for (Asset a : items) if (a.selected) { any = true; if (!s.contains(a.key())) all = false; }
        if (!any) { toast("Nothing selected"); return; }
        for (Asset a : items) if (a.selected) { if (all) s.remove(a.key()); else s.add(a.key()); }
        Prefs.setFavs(s);
        toast(all ? "Removed from favorites" : "Added to favorites");
        clearSelection();
    }

    private void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_SHORT).show(); }

    @Override public void onBackPressed() {
        if (rangeMode) { rangeMode = false; updateBar(); return; }
        if (selCount() > 0) { clearSelection(); return; }
        super.onBackPressed();
    }
}
