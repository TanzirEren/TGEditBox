package com.tg.edit.box.jxs;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import java.io.File;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public class TdManager {
    public static final int S_INIT = 0, S_NEED_API = 1, S_PHONE = 2, S_CODE = 3, S_PASSWORD = 4, S_READY = 5;
    public interface AuthListener { void onAuth(int state); default void onError(String e) {} }
    public interface FileListener { boolean onFile(TdApi.File f); default void onError(String e) {} }
    public interface Cb { void on(TdApi.Object r, String err); }
    public interface ChatsCb { void on(List<TdApi.Chat> chats); }

    private static TdManager I;
    public static synchronized TdManager get() { if (I == null) I = new TdManager(); return I; }

    private Client client;
    private Context app;
    private volatile int state = S_INIT;
    private boolean waitParams;
    public volatile long myId;
    public volatile String initError;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<AuthListener> auth = new CopyOnWriteArrayList<>();
    private final Map<Integer, List<FileListener>> files = new HashMap<>();

    public int state() { return state; }
    public void addAuth(AuthListener l) { auth.add(l); }
    public void removeAuth(AuthListener l) { auth.remove(l); }

    public synchronized void start(Context c) {
        if (client != null) return;
        app = c.getApplicationContext();
        try {
            try { Client.execute(new TdApi.SetLogVerbosityLevel(1)); } catch (Exception ignored) { }
            client = Client.create(this::onUpdate, null, null);
        } catch (Throwable t) {
            client = null;
            initError = android.util.Log.getStackTraceString(t);
        }
    }

    @SuppressWarnings({"rawtypes"})
    public void send(TdApi.Function f, Client.ResultHandler h) { if (client != null) client.send(f, h); }

    @SuppressWarnings({"rawtypes"})
    public void request(TdApi.Function f, final Cb cb) {
        send(f, r -> {
            final String e = r instanceof TdApi.Error ? ((TdApi.Error) r).message : null;
            main.post(() -> cb.on(e == null ? r : null, e));
        });
    }

    private void setState(int s) {
        state = s;
        main.post(() -> { for (AuthListener l : auth) l.onAuth(s); });
    }

    private void onUpdate(TdApi.Object o) {
        if (o instanceof TdApi.UpdateAuthorizationState) handleAuth(((TdApi.UpdateAuthorizationState) o).authorizationState);
        else if (o instanceof TdApi.UpdateFile) dispatch(((TdApi.UpdateFile) o).file);
    }

    private void handleAuth(TdApi.AuthorizationState s) {
        if (s instanceof TdApi.AuthorizationStateWaitTdlibParameters) { waitParams = true; applyApi(); }
        else if (s instanceof TdApi.AuthorizationStateWaitPhoneNumber) setState(S_PHONE);
        else if (s instanceof TdApi.AuthorizationStateWaitCode) setState(S_CODE);
        else if (s instanceof TdApi.AuthorizationStateWaitPassword) setState(S_PASSWORD);
        else if (s instanceof TdApi.AuthorizationStateReady) {
            send(new TdApi.GetMe(), r -> { if (r instanceof TdApi.User) myId = ((TdApi.User) r).id; setState(S_READY); });
        } else if (s instanceof TdApi.AuthorizationStateClosed) {
            synchronized (this) { client = null; }
            state = S_INIT;
            main.postDelayed(() -> start(app), 300);
        }
    }

    /** Sends TDLib parameters once api_id / api_hash are saved. */
    public void applyApi() {
        if (!waitParams || client == null) return;
        if (Prefs.apiId() == 0 || Prefs.apiHash().isEmpty()) { setState(S_NEED_API); return; }
        waitParams = false;
        File ext = app.getExternalFilesDir("td_files");
        TdApi.SetTdlibParameters p = new TdApi.SetTdlibParameters();
        p.databaseDirectory = new File(app.getFilesDir(), "td").getAbsolutePath();
        p.filesDirectory = (ext != null ? ext : new File(app.getFilesDir(), "td_files")).getAbsolutePath();
        p.databaseEncryptionKey = new byte[0];
        p.useFileDatabase = true; p.useChatInfoDatabase = true; p.useMessageDatabase = true; p.useSecretChats = false;
        p.apiId = Prefs.apiId(); p.apiHash = Prefs.apiHash();
        p.systemLanguageCode = "en"; p.deviceModel = Build.MODEL; p.systemVersion = Build.VERSION.RELEASE;
        p.applicationVersion = "1.0.0";
        send(p, r -> {
            if (r instanceof TdApi.Error) {
                final String e = ((TdApi.Error) r).message;
                main.post(() -> { for (AuthListener l : auth) l.onError(e); });
            }
        });
    }

    public void submitPhone(String phone, Cb cb) { request(new TdApi.SetAuthenticationPhoneNumber(phone, null), cb); }
    public void submitCode(String code, Cb cb) { request(new TdApi.CheckAuthenticationCode(code), cb); }
    public void submitPassword(String pw, Cb cb) { request(new TdApi.CheckAuthenticationPassword(pw), cb); }
    public void logout() { send(new TdApi.LogOut(), null); }

    public void loadChats(final ChatsCb cb) {
        final TdApi.ChatList list = new TdApi.ChatListMain();
        send(new TdApi.LoadChats(list, 200), ign ->
            send(new TdApi.GetChats(list, 200), r -> {
                if (!(r instanceof TdApi.Chats)) { main.post(() -> cb.on(new ArrayList<>())); return; }
                final long[] ids = ((TdApi.Chats) r).chatIds;
                final TdApi.Chat[] out = new TdApi.Chat[ids.length];
                final AtomicInteger left = new AtomicInteger(ids.length);
                if (ids.length == 0) { main.post(() -> cb.on(new ArrayList<>())); return; }
                for (int i = 0; i < ids.length; i++) {
                    final int idx = i;
                    send(new TdApi.GetChat(ids[i]), c -> {
                        if (c instanceof TdApi.Chat) out[idx] = (TdApi.Chat) c;
                        if (left.decrementAndGet() == 0) {
                            final List<TdApi.Chat> res = new ArrayList<>();
                            for (TdApi.Chat ch : out) if (ch != null && accept(ch)) res.add(ch);
                            main.post(() -> cb.on(res));
                        }
                    });
                }
            }));
    }

    private boolean accept(TdApi.Chat c) {
        if (c.type instanceof TdApi.ChatTypeSupergroup || c.type instanceof TdApi.ChatTypeBasicGroup) return true;
        return c.type instanceof TdApi.ChatTypePrivate && ((TdApi.ChatTypePrivate) c.type).userId == myId;
    }

    // ---- files ----
    private void dispatch(final TdApi.File f) {
        main.post(() -> {
            List<FileListener> l = files.get(f.id);
            if (l == null) return;
            for (FileListener x : new ArrayList<>(l)) if (x.onFile(f)) l.remove(x);
            if (l.isEmpty()) files.remove(f.id);
        });
    }

    /** Main thread. Listener gets progress updates; return true from onFile to unregister. */
    public void fetch(final int id, int priority, FileListener l) {
        List<FileListener> x = files.get(id);
        if (x == null) { x = new ArrayList<>(); files.put(id, x); }
        x.add(l);
        send(new TdApi.DownloadFile(id, priority, 0, 0, false), r -> {
            if (r instanceof TdApi.File) dispatch((TdApi.File) r);
            else if (r instanceof TdApi.Error) {
                final String e = ((TdApi.Error) r).message;
                main.post(() -> {
                    List<FileListener> y = files.remove(id);
                    if (y != null) for (FileListener z : y) z.onError(e);
                });
            }
        });
    }
}
