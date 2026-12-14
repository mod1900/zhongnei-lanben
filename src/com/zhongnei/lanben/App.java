package com.zhongnei.lanben;

import android.app.Application;
import android.os.Process;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        new Thread(new Runnable() {
            @Override
            public void run() {
                Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
                // Only warm the in-memory bank at startup. The multi-megabyte detail asset is
                // loaded lazily when needed, avoiding CPU/I/O contention with the first frame.
                QuestionBank.size();
            }
        }, "bank-warmup").start();
    }
}
