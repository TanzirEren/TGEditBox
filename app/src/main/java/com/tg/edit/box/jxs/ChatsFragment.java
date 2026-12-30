package com.tg.edit.box.jxs;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.drinkless.tdlib.TdApi;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ChatsFragment extends Fragment {
    private ChatAdapter adapter;
    private TextView count;
    private View empty;
    private final List<NeuLayout> chips = new ArrayList<>();
    private int filter;

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle b) {
        View v = i.inflate(R.layout.fragment_chats, c, false);
        final View progress = v.findViewById(R.id.progress);
        empty = v.findViewById(R.id.empty);
        count = v.findViewById(R.id.count);
        RecyclerView rv = v.findViewById(R.id.list);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ChatAdapter(new ChatAdapter.Click() {
            @Override public void on(TdApi.Chat chat) { open(chat); }
            @Override public void longOn(TdApi.Chat chat) { options(chat); }
        });
        rv.setAdapter(adapter);

        ((EditText) v.findViewById(R.id.search)).addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { adapter.setQuery(s.toString()); refreshInfo(); }
            public void afterTextChanged(Editable e) { }
        });

        LinearLayout row = v.findViewById(R.id.filters);
        for (int k = 0; k < ChatAdapter.FILTERS.length; k++) {
            final int idx = k;
            NeuLayout chip = UI.chip(requireContext(), ChatAdapter.FILTERS[k]);
            chip.setOnClickListener(x -> {
                filter = idx; adapter.setFilter(idx); updateChips(); refreshInfo();
            });
            row.addView(chip); chips.add(chip);
        }
        updateChips();

        this.progress = progress;
        count.setOnClickListener(x -> { Prefs.setBool("az", !Prefs.bool("az", false)); adapter.rebuild(); refreshInfo(); });
        int hr = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        ((TextView) v.findViewById(R.id.hello)).setText(hr < 12 ? "Good morning" : hr < 17 ? "Good afternoon" : "Good evening");
        stats = v.findViewById(R.id.stats);
        v.findViewById(R.id.heading).setOnClickListener(x -> rv.smoothScrollToPosition(0));
        return v;
    }

    private View progress;
    private TextView stats;
    private final Runnable reload = this::load;
    private final java.util.function.LongConsumer sync = id -> {
        View v = getView(); if (v != null) { v.removeCallbacks(reload); v.postDelayed(reload, 1500); }
    };
    private void load() {
        TdManager.get().loadChats(list -> {
            if (!isAdded()) return;
            progress.setVisibility(View.GONE);
            adapter.setData(list);
            refreshInfo();
            TdManager.get().loadMeta(list, () -> { if (isAdded()) { adapter.rebuild(); refreshInfo(); } });
        });
    }
    @Override public void onStart() { super.onStart(); TdManager.get().sync.add(sync); load(); }
    @Override public void onStop() { TdManager.get().sync.remove(sync); if (getView() != null) getView().removeCallbacks(reload); super.onStop(); }

    private void updateChips() { for (int k = 0; k < chips.size(); k++) UI.chipActive(chips.get(k), k == filter); }

    private void refreshInfo() {
        count.setText(adapter.count() + (adapter.count() == 1 ? " chat" : " chats") + (Prefs.bool("az", false) ? "  \u2022  A-Z \u2195" : "  \u2022  Recent \u2195"));
        stats.setText(Prefs.done().size() + " files saved   \u2022   " + android.os.Environment.getExternalStorageDirectory().getUsableSpace() / 1073741824L + " GB free");
        empty.setVisibility(adapter.count() == 0 ? View.VISIBLE : View.GONE);
    }

    private void open(TdApi.Chat chat) {
        Intent in = new Intent(getContext(), ChannelActivity.class);
        in.putExtra("chatId", chat.id);
        in.putExtra("title", ChatAdapter.name(chat));
        startActivity(in);
    }

    private void options(final TdApi.Chat chat) {
        final boolean pinned = adapter.isPinned(chat);
        new AlertDialog.Builder(requireContext()).setTitle(ChatAdapter.name(chat))
            .setItems(new String[]{pinned ? "Unpin from top" : "Pin to top", "Open"}, (d, w) -> {
                if (w == 0) {
                    Set<String> s = Prefs.pins();
                    String key = String.valueOf(chat.id);
                    if (!s.remove(key)) s.add(key);
                    Prefs.setPins(s);
                    adapter.rebuild(); refreshInfo();
                } else open(chat);
            }).show();
    }
}
