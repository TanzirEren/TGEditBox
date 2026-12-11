package com.tg.edit.box.jxs;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class ChatsFragment extends Fragment {
    private ChatAdapter adapter;
    @Nullable @Override public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle b) {
        View v = i.inflate(R.layout.fragment_chats, c, false);
        final View progress = v.findViewById(R.id.progress), empty = v.findViewById(R.id.empty);
        RecyclerView rv = v.findViewById(R.id.list);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ChatAdapter(chat -> {
            Intent in = new Intent(getContext(), ChannelActivity.class);
            in.putExtra("chatId", chat.id);
            in.putExtra("title", chat.type instanceof org.drinkless.tdlib.TdApi.ChatTypePrivate ? "Saved Messages" : chat.title);
            startActivity(in);
        });
        rv.setAdapter(adapter);
        ((EditText) v.findViewById(R.id.search)).addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { adapter.filter(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });
        TdManager.get().loadChats(list -> {
            if (!isAdded()) return;
            progress.setVisibility(View.GONE);
            adapter.setData(list);
            empty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        });
        return v;
    }
}
