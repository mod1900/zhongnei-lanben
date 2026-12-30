package com.zhongnei.lanben;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public final class Store {
    public static final int AGREEMENT_VERSION = 1;
    private static final String PREF = "zhongnei_lanben_data";
    private static final String PREF_LEGAL = "zhongnei_lanben_legal";
    private static Set<String> doneCache;
    private static Set<String> favCache;
    private static Set<String> masteredCache;
    private static SharedPreferences sp;
    private static Set<String> wrongCache;
    private static final String[] KEY_CACHE = new String[2048];
    private static int correctCountCache = -1;
    private static int answerCountCache = -1;

    private static SharedPreferences get(Context context) {
        if (sp == null) {
            sp = context.getApplicationContext().getSharedPreferences(PREF, 0);
        }
        return sp;
    }

    private static SharedPreferences legal(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF_LEGAL, 0);
    }

    public static boolean hasAgreed(Context context) {
        return legal(context).getInt("agreed_version", 0) >= 1;
    }

    public static void setAgreed(Context context) {
        legal(context).edit().putInt("agreed_version", 1).apply();
    }

    private static String key(int i) {
        if (i >= 0) {
            String[] strArr = KEY_CACHE;
            if (i < strArr.length) {
                String str = strArr[i];
                if (str == null) {
                    String strValueOf = String.valueOf(i);
                    strArr[i] = strValueOf;
                    return strValueOf;
                }
                return str;
            }
        }
        return String.valueOf(i);
    }

    private static Set<String> favSet(Context context) {
        if (favCache == null) {
            favCache = new HashSet(get(context).getStringSet("fav_set", new HashSet()));
        }
        return favCache;
    }

    private static Set<String> wrongSet(Context context) {
        if (wrongCache == null) {
            wrongCache = new HashSet(get(context).getStringSet("wrong_set", new HashSet()));
        }
        return wrongCache;
    }

    private static Set<String> doneSet(Context context) {
        if (doneCache == null) {
            doneCache = new HashSet(get(context).getStringSet("done_set", new HashSet()));
        }
        return doneCache;
    }

    private static Set<String> masteredSet(Context context) {
        if (masteredCache == null) {
            masteredCache = new HashSet(get(context).getStringSet("mastered_set", new HashSet()));
        }
        return masteredCache;
    }

    public static void record(Context context, int i, boolean z) {
        SharedPreferences.Editor editorEdit = get(context).edit();
        String strKey = key(i);
        Set<String> setDoneSet = doneSet(context);
        if (setDoneSet.add(strKey)) {
            editorEdit.putStringSet("done_set", copyOf(setDoneSet));
        }
        Set<String> setWrongSet = wrongSet(context);
        if (z) {
            if (setWrongSet.remove(strKey)) {
                editorEdit.putStringSet("wrong_set", copyOf(setWrongSet));
            }
        } else {
            if (setWrongSet.add(strKey)) {
                editorEdit.putStringSet("wrong_set", copyOf(setWrongSet));
            }
        }
        // 统计口径与答题卡一致：作答数 = 已做题数，答对数 = 已做题中最近一次答对的题数。
        syncCounters(context, editorEdit, setDoneSet, setWrongSet);
        editorEdit.apply();
    }

    /** 按当前已做/错题集合重算全局统计，避免重复作答与局部重做后计数漂移。 */
    private static void syncCounters(Context context, SharedPreferences.Editor editor, Set<String> done, Set<String> wrong) {
        int correct = 0;
        for (String str : done) {
            if (!wrong.contains(str)) {
                correct++;
            }
        }
        correctCountCache = correct;
        answerCountCache = done.size();
        editor.putInt("correct_count", correct);
        editor.putInt("answer_count", done.size());
    }

    /** SharedPreferences 会持有传入集合的引用，必须交出副本，避免之后修改缓存时写入脏数据。 */
    private static Set<String> copyOf(Set<String> set) {
        return new HashSet(set);
    }

    public static boolean isWrong(Context context, int i) {
        return wrongSet(context).contains(key(i));
    }

    public static boolean isDone(Context context, int i) {
        return doneSet(context).contains(key(i));
    }

    public static void toggleFav(Context context, int i) {
        Set<String> setFavSet = favSet(context);
        String strKey = key(i);
        if (!setFavSet.remove(strKey)) {
            setFavSet.add(strKey);
        }
        get(context).edit().putStringSet("fav_set", copyOf(setFavSet)).apply();
    }

    public static boolean isFav(Context context, int i) {
        return favSet(context).contains(key(i));
    }

    public static Set<String> getDoneSet(Context context) {
        return new HashSet(doneSet(context));
    }

    public static Set<String> getWrongSet(Context context) {
        return new HashSet(wrongSet(context));
    }

    public static Set<String> getFavSet(Context context) {
        return new HashSet(favSet(context));
    }

    /** 斩题：手动标记为已掌握，独立于对错，也不影响收藏。 */
    public static void toggleMastered(Context context, int i) {
        Set<String> set = masteredSet(context);
        String strKey = key(i);
        if (!set.remove(strKey)) {
            set.add(strKey);
        }
        get(context).edit().putStringSet("mastered_set", copyOf(set)).apply();
    }

    public static boolean isMastered(Context context, int i) {
        return masteredSet(context).contains(key(i));
    }

    public static Set<String> getMasteredSet(Context context) {
        return new HashSet(masteredSet(context));
    }

    public static int masteredCount(Context context) {
        return masteredSet(context).size();
    }

    /**
     * 重做：仅清除给定题号的作答记录（done / wrong），不取消收藏、不清除斩题标记。
     * 同时按剩余集合重算全局统计，保证各页面数字一致。
     */
    public static void resetAnswers(Context context, int[] ids) {
        if (ids == null || ids.length == 0) {
            return;
        }
        Set<String> done = doneSet(context);
        Set<String> wrong = wrongSet(context);
        boolean changed = false;
        for (int id : ids) {
            String strKey = key(id);
            changed |= done.remove(strKey);
            changed |= wrong.remove(strKey);
        }
        if (!changed) {
            return;
        }
        SharedPreferences.Editor editor = get(context).edit();
        editor.putStringSet("done_set", copyOf(done));
        editor.putStringSet("wrong_set", copyOf(wrong));
        syncCounters(context, editor, done, wrong);
        editor.apply();
    }

    public static int wrongCount(Context context) {
        return wrongSet(context).size();
    }

    public static int favCount(Context context) {
        return favSet(context).size();
    }

    public static int correctCount(Context context) {
        if (correctCountCache < 0) {
            correctCountCache = get(context).getInt("correct_count", 0);
        }
        return correctCountCache;
    }

    public static int answerCount(Context context) {
        if (answerCountCache < 0) {
            answerCountCache = get(context).getInt("answer_count", 0);
        }
        return answerCountCache;
    }

    public static int accuracy(Context context) {
        int iAnswerCount = answerCount(context);
        if (iAnswerCount == 0) {
            return 0;
        }
        return Math.round((correctCount(context) * 100.0f) / iAnswerCount);
    }

    public static int doneQuestionCount(Context context) {
        return doneSet(context).size();
    }

    /** 某一范围内的已做数量，供章节页显示分章进度。 */
    public static int doneCountOf(Context context, List<Question> list) {
        if (list == null || list.isEmpty()) {
            return 0;
        }
        Set<String> setDoneSet = doneSet(context);
        int i = 0;
        for (Question question : list) {
            if (setDoneSet.contains(key(question.id))) {
                i++;
            }
        }
        return i;
    }

    /**
     * 题库按考试题型裁剪后，剔除已删除题目的作答 / 错题 / 收藏 / 斩题记录，
     * 并按剩余集合重算全局统计，避免首页或答题卡出现无法对应的“幽灵题”。
     */
    public static void pruneDeleted(Context context) {
        Set<String> done = doneSet(context);
        Set<String> wrong = wrongSet(context);
        Set<String> fav = favSet(context);
        Set<String> mastered = masteredSet(context);
        boolean changed = retainKnown(done);
        changed |= retainKnown(wrong);
        changed |= retainKnown(fav);
        changed |= retainKnown(mastered);
        if (!changed) {
            return;
        }
        SharedPreferences.Editor editor = get(context).edit();
        editor.putStringSet("done_set", copyOf(done));
        editor.putStringSet("wrong_set", copyOf(wrong));
        editor.putStringSet("fav_set", copyOf(fav));
        editor.putStringSet("mastered_set", copyOf(mastered));
        syncCounters(context, editor, done, wrong);
        editor.apply();
    }

    private static boolean retainKnown(Set<String> set) {
        boolean changed = false;
        Iterator<String> it = set.iterator();
        while (it.hasNext()) {
            int id;
            try {
                id = Integer.parseInt(it.next());
            } catch (NumberFormatException error) {
                id = -1;
            }
            if (id <= 0 || QuestionBank.byId(id) == null) {
                it.remove();
                changed = true;
            }
        }
        return changed;
    }

    public static void clearAll(Context context) {
        get(context).edit().clear().apply();
        favCache = null;
        wrongCache = null;
        doneCache = null;
        masteredCache = null;
        correctCountCache = -1;
        answerCountCache = -1;
    }
}
