package com.zhongnei.lanben;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 答题卡筛选引擎：纯 Java，不依赖 Android，便于单元测试。
 *
 * 规则：题型、分类为多选并集；斩题、难度为单选；不同筛选行之间取交集（AND）。
 * 题目状态集合（已做 / 错题 / 收藏 / 已斩）由调用方从 Store 注入。
 */
final class BoardFilter {

    public static final String CAT_UNANSWERED = "unanswered";
    public static final String CAT_ANSWERED = "answered";
    public static final String CAT_WRONG = "wrong";
    public static final String CAT_FAV = "fav";

    public static final int MASTER_ALL = -1;
    public static final int MASTER_NO = 0;
    public static final int MASTER_YES = 1;

    /** 空集合表示「全部」。 */
    public final Set<String> types;
    public final Set<String> categories;
    /** -1 表示全部；1/2/3 对应难度星级。 */
    public final int difficulty;
    /** MASTER_ALL / MASTER_NO / MASTER_YES。 */
    public final int mastered;

    BoardFilter(Set<String> types, Set<String> categories, int difficulty) {
        this(types, categories, difficulty, MASTER_ALL);
    }

    BoardFilter(Set<String> types, Set<String> categories, int difficulty, int mastered) {
        this.types = types;
        this.categories = categories;
        this.difficulty = difficulty;
        this.mastered = mastered;
    }

    private static String key(int i) {
        return String.valueOf(i);
    }

    public static List<Question> apply(List<Question> all, BoardFilter filter,
                                       Set<String> done, Set<String> wrong, Set<String> fav) {
        return apply(all, filter, done, wrong, fav, new java.util.HashSet<String>());
    }

    public static List<Question> apply(List<Question> all, BoardFilter filter,
                                       Set<String> done, Set<String> wrong, Set<String> fav,
                                       Set<String> masteredSet) {
        List<Question> out = new ArrayList<>();
        for (Question question : all) {
            if (filter.types != null && !filter.types.isEmpty() && !filter.types.contains(question.type)) {
                continue;
            }
            if (filter.categories != null && !filter.categories.isEmpty()) {
                boolean answered = done.contains(key(question.id));
                boolean isWrong = wrong.contains(key(question.id));
                boolean isFav = fav.contains(key(question.id));
                boolean hit = false;
                if (filter.categories.contains(CAT_ANSWERED) && answered) {
                    hit = true;
                }
                if (filter.categories.contains(CAT_UNANSWERED) && !answered) {
                    hit = true;
                }
                if (filter.categories.contains(CAT_WRONG) && isWrong) {
                    hit = true;
                }
                if (filter.categories.contains(CAT_FAV) && isFav) {
                    hit = true;
                }
                if (!hit) {
                    continue;
                }
            }
            if (filter.difficulty >= 0 && question.difficulty != filter.difficulty) {
                continue;
            }
            if (filter.mastered != MASTER_ALL) {
                boolean isMastered = masteredSet.contains(key(question.id));
                if (filter.mastered == MASTER_YES && !isMastered) {
                    continue;
                }
                if (filter.mastered == MASTER_NO && isMastered) {
                    continue;
                }
            }
            out.add(question);
        }
        return out;
    }

    public static Stats stats(List<Question> list, Set<String> done, Set<String> wrong) {
        int answered = 0;
        int wrongCount = 0;
        for (Question question : list) {
            if (done.contains(key(question.id))) {
                answered++;
                if (wrong.contains(key(question.id))) {
                    wrongCount++;
                }
            }
        }
        int correct = answered - wrongCount;
        return new Stats(list.size(), answered, wrongCount, correct);
    }

    static final class Stats {
        final int total;
        final int answered;
        final int wrong;
        final int correct;

        Stats(int total, int answered, int wrong, int correct) {
            this.total = total;
            this.answered = answered;
            this.wrong = wrong;
            this.correct = correct;
        }

        double accuracy() {
            return this.answered == 0 ? 0.0 : (this.correct * 100.0) / this.answered;
        }
    }
}
