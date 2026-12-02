package com.zhongnei.lanben;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/**
 * 学习数据存储：正确/错误记录、错题本、收藏、累计统计
 */
public final class Store {
    private static final String PREF = "zhongnei_lanben_data";
    private static SharedPreferences sp;

    private static SharedPreferences get(Context c) {
        if (sp == null) sp = c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
        return sp;
    }

    /** 记录一次作答 result: true 正确 false 错误 */
    public static void record(Context c, int qid, boolean correct) {
        SharedPreferences p = get(c);
        SharedPreferences.Editor e = p.edit();
        e.putBoolean("done_" + qid, true);
        Set<String> wrong = new HashSet<>(p.getStringSet("wrong_set", new HashSet<String>()));
        String key = String.valueOf(qid);
        if (correct) {
            e.putBoolean("wrong_" + qid, false);
            wrong.remove(key); // 答对后自动移出错题本
            e.putInt("correct_count", p.getInt("correct_count", 0) + 1);
        } else {
            e.putBoolean("wrong_" + qid, true);
            wrong.add(key);
        }
        e.putStringSet("wrong_set", wrong);
        e.putInt("answer_count", p.getInt("answer_count", 0) + 1);
        e.apply();
    }

    public static boolean isWrong(Context c, int qid) {
        return get(c).getBoolean("wrong_" + qid, false);
    }

    public static boolean isDone(Context c, int qid) {
        return get(c).getBoolean("done_" + qid, false);
    }

    public static void toggleFav(Context c, int qid) {
        Set<String> fav = new HashSet<>(get(c).getStringSet("fav_set", new HashSet<String>()));
        String k = String.valueOf(qid);
        if (fav.contains(k)) fav.remove(k); else fav.add(k);
        get(c).edit().putStringSet("fav_set", fav).apply();
    }

    public static boolean isFav(Context c, int qid) {
        return get(c).getStringSet("fav_set", new HashSet<String>()).contains(String.valueOf(qid));
    }

    public static Set<String> getWrongSet(Context c) {
        return new HashSet<>(get(c).getStringSet("wrong_set", new HashSet<String>()));
    }

    public static Set<String> getFavSet(Context c) {
        return new HashSet<>(get(c).getStringSet("fav_set", new HashSet<String>()));
    }

    /** 答对次数 */
    public static int correctCount(Context c) { return get(c).getInt("correct_count", 0); }
    /** 累计作答次数 */
    public static int answerCount(Context c) { return get(c).getInt("answer_count", 0); }
    /** 正确率（百分数整数） */
    public static int accuracy(Context c) {
        int a = answerCount(c);
        return a == 0 ? 0 : (int) (correctCount(c) * 100f / a);
    }

    /** 已做题目数（去重） */
    public static int doneQuestionCount(Context c) {
        int n = 0;
        for (Question q : QuestionBank.getAll()) if (isDone(c, q.id)) n++;
        return n;
    }

    /** 清除全部学习记录 */
    public static void clearAll(Context c) {
        get(c).edit().clear().apply();
    }
}
