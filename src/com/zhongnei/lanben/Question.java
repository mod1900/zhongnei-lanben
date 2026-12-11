package com.zhongnei.lanben;

import java.util.Arrays;

/**
 * 题目模型：支持八种题型
 * single  单选（4选项，answer 为索引）
 * multi   多选（5选项，answers 为索引集合）
 * judge   判断（answer 为 "√" 或 "×"）
 * blank   填空（blanks 为各空答案）
 * term/short/essay/case  名词解释/简答/问答/病案分析（reference 为参考答案）
 */
public class Question {
    public static final String SINGLE="single", MULTI="multi", JUDGE="judge", BLANK="blank",
            TERM="term", SHORT="short", ESSAY="essay", CASE="case";

    public int id;
    public final String chapter;
    public final String disease;   // 具体病种（如 胃痛、呕吐），用于章节细化
    public final String type;
    public final String stem;
    public final String[] options;   // 选择题选项
    public final int answer;         // 单选答案索引（-1 表示非单选）
    public final int[] answers;      // 多选答案索引集合
    public final String judgeAnswer; // 判断答案 √/×
    public final String[] blanks;    // 填空答案
    public final String reference;   // 主观题参考答案
    public final String analysis;    // 解析
    public final int difficulty;

    // 兼容旧单选题
    public Question(int id, String chapter, String stem, String a, String b, String c, String d,
                    int answer, String analysis, int difficulty) {
        this(id, chapter, chapter, SINGLE, stem, new String[]{a,b,c,d}, answer, null, null, null,
                null, analysis, difficulty);
    }

    public Question(int id, String chapter, String disease, String type, String stem, String[] options,
                    int answer, int[] answers, String judgeAnswer, String[] blanks,
                    String reference, String analysis, int difficulty) {
        this.id = id;
        this.chapter = chapter;
        this.disease = disease == null ? chapter : disease;
        this.type = type;
        // 题库文本来自 PDF 提取，载入时统一清洗：合并硬折行、保留结构换行、清除不可见字符
        this.stem = TextUtil.normalize(stem);
        this.options = TextUtil.normalizeAll(options);
        this.answer = answer;
        this.answers = answers == null ? new int[0] : answers;
        this.judgeAnswer = judgeAnswer == null ? "" : judgeAnswer.trim();
        this.blanks = TextUtil.normalizeAll(blanks);
        this.reference = TextUtil.normalize(reference);
        this.analysis = TextUtil.normalize(analysis);
        this.difficulty = difficulty;
    }

    public boolean isObjective() {
        return SINGLE.equals(type) || MULTI.equals(type) || JUDGE.equals(type);
    }

    public String typeName() {
        if (SINGLE.equals(type)) return "单选题";
        if (MULTI.equals(type)) return "多选题";
        if (JUDGE.equals(type)) return "判断题";
        if (BLANK.equals(type)) return "填空题";
        if (TERM.equals(type)) return "名词解释";
        if (SHORT.equals(type)) return "简答题";
        if (ESSAY.equals(type)) return "问答题";
        if (CASE.equals(type)) return "病案分析";
        return "题目";
    }
}
