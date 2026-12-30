package com.zhongnei.lanben;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Pure-Java checks for the board filter engine: multi-select union, cross-row AND, stats. */
public final class BoardFilterTest {
    private static int assertions;

    public static void main(String[] args) {
        List<Question> all = QuestionBank.getAll();
        check(all.size() == 847, "题库总数 847");

        Set<String> done = new HashSet<>();
        Set<String> wrong = new HashSet<>();
        Set<String> fav = new HashSet<>();

        List<Question> single = pick(all, Question.A1);
        List<Question> a2 = pick(all, Question.A2);
        List<Question> caseQ = pick(all, Question.CASE);
        check(single.size() == 405, "A1型题数量");
        check(a2.size() == 379, "A2型题数量");
        check(caseQ.size() == 63, "病例分析题数量");

        // 用前若干题构造作答 / 收藏状态
        for (int i = 0; i < 20; i++) {
            done.add(String.valueOf(single.get(i).id));
        }
        for (int i = 0; i < 8; i++) {
            wrong.add(String.valueOf(single.get(i).id));
        }
        for (int i = 15; i < 25; i++) {
            fav.add(String.valueOf(single.get(i).id));
        }

        // 题型单选：只保留 A1
        BoardFilter onlySingle = new BoardFilter(set(Question.A1), new HashSet<String>(), -1);
        List<Question> r1 = BoardFilter.apply(all, onlySingle, done, wrong, fav);
        check(r1.size() == single.size(), "A1 型题过滤后数量与题库一致");
        for (Question q : r1) {
            check(Question.A1.equals(q.type), "结果全部为 A1 型题");
        }

        // 题型多选并集：A1 + A2
        BoardFilter singleOrJudge = new BoardFilter(set(Question.A1, Question.A2), new HashSet<String>(), -1);
        List<Question> r2 = BoardFilter.apply(all, singleOrJudge, done, wrong, fav);
        check(r2.size() == single.size() + a2.size(), "题型多选取并集");
        for (Question q : r2) {
            check(Question.A1.equals(q.type) || Question.A2.equals(q.type), "结果落在并集内");
        }

        // 分类多选并集：做错 + 收藏
        Set<String> cats = new LinkedHashSet<>();
        cats.add(BoardFilter.CAT_WRONG);
        cats.add(BoardFilter.CAT_FAV);
        BoardFilter wrongOrFav = new BoardFilter(new HashSet<String>(), cats, -1);
        List<Question> r3 = BoardFilter.apply(all, wrongOrFav, done, wrong, fav);
        for (Question q : r3) {
            check(wrong.contains(String.valueOf(q.id)) || fav.contains(String.valueOf(q.id)),
                    "分类多选结果为做错或收藏");
        }
        check(r3.size() >= wrong.size() + fav.size() - overlap(wrong, fav), "分类并集数量不小于并集");

        // 跨行交集：A1 且 做错
        BoardFilter singleAndWrong = new BoardFilter(set(Question.A1), set(BoardFilter.CAT_WRONG), -1);
        List<Question> r4 = BoardFilter.apply(all, singleAndWrong, done, wrong, fav);
        check(r4.size() == wrong.size(), "题型与分类跨行取交集");
        for (Question q : r4) {
            check(Question.A1.equals(q.type) && wrong.contains(String.valueOf(q.id)), "交集结果正确");
        }

        // 难度过滤：3 星
        BoardFilter diff3 = new BoardFilter(new HashSet<String>(), new HashSet<String>(), 3);
        List<Question> r5 = BoardFilter.apply(all, diff3, done, wrong, fav);
        check(r5.size() > 20, "3 星题样本充足");
        for (Question q : r5) {
            check(q.difficulty == 3, "结果全部为 3 星");
        }

        // 空结果：病案 + 做错（病案未做错任何题）
        BoardFilter empty = new BoardFilter(set(Question.CASE), set(BoardFilter.CAT_WRONG), -1);
        List<Question> r6 = BoardFilter.apply(all, empty, done, wrong, fav);
        check(r6.isEmpty(), "无匹配题目时空结果");

        // 统计口径：未答为 0 时正确率 0；已答 = 对 + 错
        BoardFilter.Stats s0 = BoardFilter.stats(new ArrayList<Question>(), done, wrong);
        check(s0.total == 0 && s0.answered == 0 && s0.wrong == 0 && s0.correct == 0, "空集合统计为 0");
        check(Math.abs(s0.accuracy()) < 1e-9, "未答题正确率为 0");

        List<Question> answeredPool = new ArrayList<>(single.subList(0, 20));
        BoardFilter.Stats s1 = BoardFilter.stats(answeredPool, done, wrong);
        check(s1.total == 20, "统计总数");
        check(s1.answered == 20, "已答 20");
        check(s1.wrong == 8, "答错 8");
        check(s1.correct == 12, "答对 12");
        check(Math.abs(s1.accuracy() - 60.0) < 1e-9, "正确率 12/20 = 60.0%");

        // 斩题维度：已斩 / 未斩互补，且与其它行取交集
        Set<String> mastered = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            mastered.add(String.valueOf(single.get(i).id));
        }
        BoardFilter masteredOnly = new BoardFilter(new HashSet<String>(), new HashSet<String>(), -1,
                BoardFilter.MASTER_YES);
        List<Question> m1 = BoardFilter.apply(all, masteredOnly, done, wrong, fav, mastered);
        check(m1.size() == mastered.size(), "已斩筛选只保留已斩题目");
        for (Question q : m1) {
            check(mastered.contains(String.valueOf(q.id)), "已斩结果均在已斩集合内");
        }

        BoardFilter notMastered = new BoardFilter(new HashSet<String>(), new HashSet<String>(), -1,
                BoardFilter.MASTER_NO);
        List<Question> m2 = BoardFilter.apply(all, notMastered, done, wrong, fav, mastered);
        check(m2.size() == all.size() - mastered.size(), "未斩筛选为全库减去已斩");

        BoardFilter masteredAndWrong = new BoardFilter(new HashSet<String>(), set(BoardFilter.CAT_WRONG), -1,
                BoardFilter.MASTER_YES);
        List<Question> m3 = BoardFilter.apply(all, masteredAndWrong, done, wrong, fav, mastered);
        check(m3.size() == 8, "已斩 且 做错 = 前 8 题");
        for (Question q : m3) {
            check(mastered.contains(String.valueOf(q.id)) && wrong.contains(String.valueOf(q.id)), "斩题与分类交集正确");
        }

        // 空集合下按题型过滤：区间限定后（如病种）数量只减不增
        BoardFilter caseOnly = new BoardFilter(set(Question.CASE), new HashSet<String>(), -1);
        check(BoardFilter.apply(all, caseOnly, done, wrong, fav, mastered).size() == caseQ.size(), "病案题型数量一致");

        // 章节范围：脾胃病证（含 7 个病种），筛选结果始终落在本章内
        List<Question> chapterScope = new ArrayList<>(QuestionBank.getByChapter("脾胃病证"));
        int chapterTotal = chapterScope.size();
        check(chapterTotal == QuestionBank.chapterCount("脾胃病证") && chapterTotal > 100, "章节题量与题库索引一致");
        BoardFilter chapterAll = new BoardFilter(new HashSet<String>(), new HashSet<String>(), -1);
        check(BoardFilter.apply(chapterScope, chapterAll, done, wrong, fav, mastered).size() == chapterTotal, "章节范围默认全部");
        BoardFilter chapterSingle = new BoardFilter(set(Question.A1), new HashSet<String>(), -1);
        List<Question> cs = BoardFilter.apply(chapterScope, chapterSingle, done, wrong, fav, mastered);
        check(cs.size() > 0 && cs.size() < chapterTotal, "章节内 A1 型题为章节子集");
        for (Question q : cs) {
            check("脾胃病证".equals(q.chapter) && Question.A1.equals(q.type), "章节内结果均属于本章且为 A1 型题");
        }
        int expectedChapterWrong = 0;
        for (Question q : chapterScope) {
            if (wrong.contains(String.valueOf(q.id))) {
                expectedChapterWrong++;
            }
        }
        BoardFilter chapterWrong = new BoardFilter(new HashSet<String>(), set(BoardFilter.CAT_WRONG), -1);
        check(BoardFilter.apply(chapterScope, chapterWrong, done, wrong, fav, mastered).size() == expectedChapterWrong,
                "章节内做错筛选数量与集合交集一致");

        System.out.println("BoardFilterTest 通过，断言 " + assertions + " 条");
    }

    private static List<Question> pick(List<Question> all, String type) {
        List<Question> out = new ArrayList<>();
        for (Question q : all) {
            if (type.equals(q.type)) {
                out.add(q);
            }
        }
        return out;
    }

    private static Set<String> set(String... keys) {
        Set<String> out = new LinkedHashSet<>();
        for (String k : keys) {
            out.add(k);
        }
        return out;
    }

    private static int overlap(Set<String> a, Set<String> b) {
        int n = 0;
        for (String s : a) {
            if (b.contains(s)) {
                n++;
            }
        }
        return n;
    }

    private static void check(boolean cond, String message) {
        assertions++;
        if (!cond) {
            throw new IllegalStateException("BoardFilterTest 失败：" + message);
        }
    }
}
