package com.zhongnei.lanben;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/**
 * 学习数据存储：正确/错误记录、错题本、收藏、累计统计。
 * 性能要点：收藏/错题/已做集合在内存中缓存引用，避免逐题遍历与反复磁盘查询。
 */
public final class Store {
    private static final String PREF = "zhongnei_lanben_data";
    private static SharedPreferences sp;

    private static SharedPreferences get(Context c) {
        if (sp == null) sp = c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
        return sp;
    }

    // 内存缓存：避免每次 new HashSet 与频繁 SP 查询
    private static Set<String> favCache, wrongCache, doneCache;

    private static Set<String> favSet(Context c) {
        if (favCache == null) favCache = new HashSet<>(get(c).getStringSet("fav_set", new HashSet<String>()));
        return favCache;
    }
    private static Set<String> wrongSet(Context c) {
        if (wrongCache == null) wrongCache = new HashSet<>(get(c).getStringSet("wrong_set", new HashSet<String>()));
        return wrongCache;
    }
    private static Set<String> doneSet(Context c) {
        if (doneCache == null) doneCache = new HashSet<>(get(c).getStringSet("done_set", new HashSet<String>()));
        return doneCache;
    }

    /** 记录一次作答 result: true 正确 false 错误 */
    public static void record(Context c, int qid, boolean correct) {
        SharedPreferences p = get(c);
        SharedPreferences.Editor e = p.edit();
        String key = String.valueOf(qid);

        Set<String> done = doneSet(c);
        if (done.add(key)) {
            e.putStringSet("done_set", new HashSet<>(done));
            e.putBoolean("done_" + qid, true);
        }

        Set<String> wrong = wrongSet(c);
        if (correct) {
            e.putBoolean("wrong_" + qid, false);
            if (wrong.remove(key)) e.putStringSet("wrong_set", new HashSet<>(wrong));
            e.putInt("correct_count", p.getInt("correct_count", 0) + 1);
        } else {
            e.putBoolean("wrong_" + qid, true);
            if (wrong.add(key)) e.putStringSet("wrong_set", new HashSet<>(wrong));
        }
        e.putInt("answer_count", p.getInt("answer_count", 0) + 1);
        e.apply();
    }

    public static boolean isWrong(Context c, int qid) {
        return wrongSet(c).contains(String.valueOf(qid));
    }

    public static boolean isDone(Context c, int qid) {
        return doneSet(c).contains(String.valueOf(qid));
    }

    public static void toggleFav(Context c, int qid) {
        Set<String> fav = favSet(c);
        String k = String.valueOf(qid);
        if (!fav.remove(k)) fav.add(k);
        get(c).edit().putStringSet("fav_set", new HashSet<>(fav)).apply();
    }

    public static boolean isFav(Context c, int qid) {
        return favSet(c).contains(String.valueOf(qid));
    }

    public static Set<String> getWrongSet(Context c) {
        return new HashSet<>(wrongSet(c));
    }

    public static Set<String> getFavSet(Context c) {
        return new HashSet<>(favSet(c));
    }

    /** 答对次数 */
    public static int correctCount(Context c) { return get(c).getInt("correct_count", 0); }
    /** 累计作答次数 */
    public static int answerCount(Context c) { return get(c).getInt("answer_count", 0); }
    /** 正确率（百分数整数） */
    public static int accuracy(Context c) {
        int a = answerCount(c);
        return a == 0 ? 0 : Math.round(correctCount(c) * 100f / a);
    }

    /** 已做题目数（去重，O(1) 读取缓存集合大小） */
    public static int doneQuestionCount(Context c) {
        return doneSet(c).size();
    }

    /** 清除全部学习记录（同时清空内存缓存） */
    public static void clearAll(Context c) {
        get(c).edit().clear().apply();
        favCache = null;
        wrongCache = null;
        doneCache = null;
    }
}
