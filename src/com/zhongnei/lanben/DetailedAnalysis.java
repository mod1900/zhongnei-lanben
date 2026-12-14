package com.zhongnei.lanben;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Lazy, background-loaded detailed analysis with a permanent short-text fallback in the UI. */
public final class DetailedAnalysis {
    private static final String ASSET = "detailed_analysis.tsv";
    private static final String KEY_ENABLED = "detailed_enabled";
    private static final String PREF = "zhongnei_lanben_detail";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final List<Runnable> WAITING = new ArrayList<>();

    private static volatile Map<Integer, String> cache;
    private static volatile boolean loading;
    private static volatile boolean loadFailed;

    private DetailedAnalysis() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, false);
    }

    public static void setEnabled(Context context, boolean enabled) {
        if (enabled) {
            // A deliberate retry is allowed after the user switches the feature off and on again.
            loadFailed = false;
        }
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public static boolean isLoaded() {
        return cache != null;
    }

    public static boolean isLoading() {
        return loading;
    }

    public static boolean hasFailed() {
        return loadFailed;
    }

    public static String get(int questionId) {
        Map<Integer, String> snapshot = cache;
        return snapshot == null ? null : snapshot.get(questionId);
    }

    public static void preload(Context context, Runnable callback) {
        if (cache != null || loadFailed) {
            post(callback);
            return;
        }

        final Context appContext = context.getApplicationContext();
        synchronized (WAITING) {
            // Re-check under the lock: a load can complete between the fast path and this lock.
            if (cache != null || loadFailed) {
                post(callback);
                return;
            }
            if (callback != null) {
                WAITING.add(callback);
            }
            if (loading) {
                return;
            }
            loading = true;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
                Map<Integer, String> loaded = read(appContext);
                List<Runnable> callbacks;
                synchronized (WAITING) {
                    if (loaded == null) {
                        loadFailed = true;
                    } else {
                        cache = Collections.unmodifiableMap(loaded);
                        loadFailed = false;
                    }
                    loading = false;
                    callbacks = new ArrayList<>(WAITING);
                    WAITING.clear();
                }
                for (Runnable runnable : callbacks) {
                    post(runnable);
                }
            }
        }, "detail-analysis-load").start();
    }

    public static Map<Integer, String> read(Context context) {
        try (InputStreamReader reader = new InputStreamReader(
                context.getAssets().open(ASSET), "UTF-8")) {
            return DetailedAnalysisParser.parse(reader, QuestionBank.size());
        } catch (Exception error) {
            return null;
        }
    }

    private static void post(Runnable callback) {
        if (callback != null) {
            MAIN.post(callback);
        }
    }
}
