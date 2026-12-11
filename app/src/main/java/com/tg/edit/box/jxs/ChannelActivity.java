package com.tg.edit.box.jxs;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.drinkless.tdlib.TdApi;
import java.util.ArrayList;
import java.util.List;

public class ChannelActivity extends BaseActivity {
    private static final String[] CATS = {"All", "Video", "Audio", "Photo", "Files", "Motion"};
    private long chatId, fromId;
    private int cat, gen;
    private boolean loading, end;
    private final List<Asset> items = new ArrayList<>();
    private MediaAdapter adapter;
    private View progress, empty;
    private final List<NeuLayout> chips = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_channel);
        chatId = getIntent().getLongExtra("chatId", 0);
        ((TextView) findViewById(R.id.title)).setText(getIntent().getStringExtra("title"));
        progress = findViewById(R.id.progress); empty = findViewById(R.id.empty);
        View back = findViewById(R.id.back); Anim.press(back); back.setOnClickListener(v -> finish());

        LinearLayout cats = findViewById(R.id.cats);
        for (int i = 0; i < CATS.length; i++) {
            final int k = i;
            NeuLayout c = UI.chip(this, CATS[i]);
            c.setOnClickListener(v -> select(k));
            cats.addView(c); chips.add(c);
        }

        Session.items = items;
        adapter = new MediaAdapter(this, items, new MediaAdapter.Click() {
            @Override public void open(int pos) {
                if (pos < 0) return;
                Intent in = new Intent(ChannelActivity.this, PreviewActivity.class);
                in.putExtra("idx", pos); startActivity(in);
            }
            @Override public void download(Asset a) { DownloadHelper.download(ChannelActivity.this, a); }
        });
        final RecyclerView rv = findViewById(R.id.grid);
        rv.setLayoutManager(new GridLayoutManager(this, 3));
        rv.setAdapter(adapter);
        rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(RecyclerView r, int dx, int dy) { if (!r.canScrollVertically(1)) loadMore(); }
        });
        select(0);
    }

    private void select(int c) {
        cat = c; gen++; fromId = 0; end = false; loading = false;
        int n = items.size(); items.clear(); adapter.notifyItemRangeRemoved(0, n); adapter.reset();
        for (int i = 0; i < chips.size(); i++) UI.chipActive(chips.get(i), i == c);
        empty.setVisibility(View.GONE);
        loadMore();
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
        if (loading || end) return;
        loading = true; progress.setVisibility(View.VISIBLE);
        final int myGen = gen;
        TdApi.SearchChatMessages q = new TdApi.SearchChatMessages();
        q.chatId = chatId; q.query = ""; q.fromMessageId = fromId; q.offset = 0; q.limit = 50; q.filter = filter();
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
            if (ms == null || ms.length == 0) end = true;
            int start = items.size();
            if (ms != null) for (TdApi.Message m : ms) { Asset a = Asset.from(m); if (a != null) items.add(a); }
            int added = items.size() - start;
            if (added > 0) adapter.notifyItemRangeInserted(start, added);
            empty.setVisibility(items.isEmpty() && end ? View.VISIBLE : View.GONE);
            if (!end && added < 12) loadMore();
        });
    }
}
