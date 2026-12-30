package com.zhongnei.lanben;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Pure-Java regression checks for the question bank and text normalization. */
public final class CoreRegressionTest {
    private static final String EXPECTED_DATA_SHA256 = "5af566504d9c32baeb351291bff6736ff15c914af4ca646dc36a241bcdfc6ee4";
    private static int assertions;
    private static final Set<String> ALLOWED_DISEASES = new HashSet<>(Arrays.asList(
            "胃痛", "呕吐", "呃逆", "腹痛", "泄泻", "痢疾", "便秘",
            "胁痛", "黄疸", "鼓胀", "水肿", "淋证",
            "血证", "内伤发热", "虚劳", "瘿病", "消渴", "汗证", "积聚", "癌病"));
    private static final String[] DISEASE_ORDER = {
            "胃痛", "呕吐", "呃逆", "腹痛", "泄泻", "痢疾", "便秘",
            "胁痛", "黄疸", "鼓胀", "水肿", "淋证",
            "血证", "内伤发热", "虚劳", "瘿病", "消渴", "汗证", "积聚", "癌病"
    };
    private static final int[] DISEASE_COUNTS = {
            41, 45, 43, 34, 44, 35, 35, 42, 41, 43, 42, 31, 91, 42, 46, 30, 47, 23, 43, 49
    };

    public static void main(String[] args) throws Exception {
        check(QuestionBank.size() == 847, "题库总数应为 847（仅保留 A1、A2 与病例分析题）");
        check(QuestionBank.CHAPTERS.length == 6, "大类数量");
        check(QuestionBank.SECTIONS.length == 6, "大类索引数量");
        int diseases = 0;
        for (String[] section : QuestionBank.SECTIONS) {
            diseases += section.length - 1;
        }
        check(diseases == 20, "病种数量应为 20");
        check(ALLOWED_DISEASES.size() == 20, "病种白名单数量");

        int[] expectedTypeCounts = {405, 379, 63};
        String[] types = {Question.A1, Question.A2, Question.CASE};
        for (int i = 0; i < types.length; i++) {
            check(QuestionBank.getByType(types[i]).size() == expectedTypeCounts[i],
                    "题型数量不匹配: " + types[i]);
        }
        String[] removedTypes = {Question.SINGLE, Question.MULTI, Question.JUDGE, Question.BLANK,
                Question.TERM, Question.SHORT, Question.ESSAY};
        for (String removed : removedTypes) {
            check(QuestionBank.getByType(removed).isEmpty(), "非考试题型应已删除: " + removed);
        }

        List<Question> all = QuestionBank.getAll();
        int previousId = 0;
        for (int i = 0; i < all.size(); i++) {
            Question question = all.get(i);
            check(question.id > previousId, "ID 必须严格递增（保留原题号）");
            previousId = question.id;
            check(QuestionBank.byId(question.id) == question, "ID 索引应返回同一对象");
            check(question.stem != null && !question.stem.isEmpty(), "题干不能为空: " + question.id);
            check(question.chapter != null && question.disease != null, "分类不能为空");
            check(ALLOWED_DISEASES.contains(question.disease), "发现范围外病种: " + question.id);
            check(Question.A1.equals(question.type) || Question.A2.equals(question.type)
                    || Question.CASE.equals(question.type), "只允许 A1 / A2 / 病例分析题: " + question.id);
            if (question.typeCode == Question.T_SINGLE) {
                check("A1型题".equals(question.typeLabel) || "A2型题".equals(question.typeLabel),
                        "选择题题型徽章应为 A1型题 / A2型题: " + question.id);
                check(question.options.length == 4, "A1/A2 型题应有四个选项");
                check(question.answer >= 0 && question.answer < 4, "单选答案越界");
                check(question.analysis != null && !question.analysis.isEmpty(), "选择题不能缺少解析: " + question.id);
            } else {
                check("病例分析题".equals(question.typeLabel), "病例分析题徽章有误: " + question.id);
                check(question.reference != null && !question.reference.isEmpty(), "病例分析题不能缺少参考答案: " + question.id);
            }
        }
        check("A1型题".equals(Question.labelForType(Question.A1)) && "A2型题".equals(Question.labelForType(Question.A2))
                && "病例分析题".equals(Question.labelForType(Question.CASE)), "题型展示名");
        check(QuestionBank.byId(0) == null && QuestionBank.byId(-1) == null
                && QuestionBank.byId(1779) == null, "非法 ID 应返回 null");

        int chapterTotal = 0;
        for (String chapter : QuestionBank.CHAPTERS) {
            int count = QuestionBank.chapterCount(chapter);
            check(count == QuestionBank.getByChapter(chapter).size(), "章节计数与列表不一致");
            chapterTotal += count;
        }
        check(chapterTotal == all.size(), "章节计数总和应等于题库总数");
        int diseaseTotal = 0;
        for (int i = 0; i < DISEASE_ORDER.length; i++) {
            String disease = DISEASE_ORDER[i];
            check(QuestionBank.diseaseCount(disease) == DISEASE_COUNTS[i], "病种题量不匹配: " + disease);
            check(QuestionBank.getByDisease(disease).size() == DISEASE_COUNTS[i], "病种列表不匹配: " + disease);
            diseaseTotal += DISEASE_COUNTS[i];
        }
        check(diseaseTotal == all.size(), "病种计数总和应等于题库总数");

        // 第 791 / 792 / 1639 题在 A3 病例组题中，已随无关题型删除；其原题号不能被后续题目复用。
        check(QuestionBank.byId(791) == null && QuestionBank.byId(792) == null
                && QuestionBank.byId(1639) == null, "已删除题目的题号不应被重新占用");
        check(QuestionBank.byId(1778) != null && Question.CASE.equals(QuestionBank.byId(1778).type),
                "末尾病例分析题应保留原题号 1778");

        Set<String> selected = new LinkedHashSet<>(Arrays.asList("1778", "bad", "2", "0", "21", "2"));
        List<Question> collected = QuestionBank.collectByIds(selected);
        check(collected.size() == 3, "收藏/错题筛选应去重并忽略非法 ID");
        check(collected.get(0).id == 2 && collected.get(1).id == 21
                && collected.get(2).id == 1778, "筛选结果应保持题库顺序");
        check(QuestionBank.collectByIds(null).isEmpty(), "null 集合应返回空列表");
        check(QuestionBank.collectByIds(new HashSet<String>()).isEmpty(), "空集合应返回空列表");

        checkText(null, "");
        checkText("  胃痛  ", "胃痛");
        checkText("第一行\r\n第二行", "第一行第二行");
        checkText("abc\n123", "abc 123");
        checkText("诊断：胃痛。\n证候类型：寒邪。", "诊断：胃痛。\n证候类型：寒邪。");
        checkText("诊断：胃痛。治法：温胃。", "诊断：胃痛。\n治法：温胃。");
        checkText("\u00a0胃\u200b痛\u3000", "胃痛");
        checkText("①临床表现：\n局部灼热\n②治法：清热", "①临床表现：局部灼热\n②治法：清热");
        checkText("A  B\n\nC", "A B C");

        String hash = bankHash(all);
        System.out.println("Question bank SHA-256: " + hash);
        if (!EXPECTED_DATA_SHA256.isEmpty()) {
            check(EXPECTED_DATA_SHA256.equals(hash), "题库清洗后的完整数据发生变化");
        }
        System.out.println("Core regression tests passed (" + assertions + " assertions).");
    }

    private static void checkText(String input, String expected) {
        String actual = TextUtil.normalize(input);
        check(expected.equals(actual), "文本清洗不匹配\n输入: " + input + "\n期望: " + expected + "\n实际: " + actual);
    }

    private static String bankHash(List<Question> questions) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        for (Question question : questions) {
            updateInt(digest, question.id);
            updateString(digest, question.chapter);
            updateString(digest, question.disease);
            updateString(digest, question.type);
            updateString(digest, question.stem);
            updateStrings(digest, question.options);
            updateInt(digest, question.answer);
            updateInt(digest, question.answersMask);
            for (int answer : question.answers) {
                updateInt(digest, answer);
            }
            updateString(digest, question.judgeAnswer);
            updateStrings(digest, question.blanks);
            updateString(digest, question.reference);
            updateString(digest, question.analysis);
            updateInt(digest, question.difficulty);
        }
        StringBuilder result = new StringBuilder(64);
        for (byte value : digest.digest()) {
            result.append(String.format("%02x", value & 0xff));
        }
        return result.toString();
    }

    private static void updateStrings(MessageDigest digest, String[] values) {
        updateInt(digest, values.length);
        for (String value : values) {
            updateString(digest, value);
        }
    }

    private static void updateString(MessageDigest digest, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        updateInt(digest, bytes.length);
        digest.update(bytes);
    }

    private static void updateInt(MessageDigest digest, int value) {
        digest.update(ByteBuffer.allocate(4).putInt(value).array());
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
