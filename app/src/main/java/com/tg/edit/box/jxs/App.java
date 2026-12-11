package com.tg.edit.box.jxs;

import android.app.Application;
public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        CrashLog.install(this);
        Prefs.init(this);
        TdManager.get().start(this);
    }
}
