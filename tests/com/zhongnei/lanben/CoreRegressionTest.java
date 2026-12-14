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
    private static final String EXPECTED_DATA_SHA256 = "2289446e3920eab09dbcddf4e7773911c2b691b99325f4e504058be36d1c246b";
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
            86, 103, 83, 74, 91, 91, 92, 84, 89, 90, 83, 89, 153, 80, 91, 67, 90, 61, 88, 93
    };

    public static void main(String[] args) throws Exception {
        check(QuestionBank.size() == 1778, "题库总数应为 1778");
        check(QuestionBank.CHAPTERS.length == 6, "大类数量");
        check(QuestionBank.SECTIONS.length == 6, "大类索引数量");
        int diseases = 0;
        for (String[] section : QuestionBank.SECTIONS) {
            diseases += section.length - 1;
        }
        check(diseases == 20, "病种数量应为 20");
        check(ALLOWED_DISEASES.size() == 20, "病种白名单数量");

        int[] expectedTypeCounts = {1144, 105, 70, 114, 115, 84, 83, 63};
        String[] types = {Question.SINGLE, Question.MULTI, Question.JUDGE, Question.BLANK,
                Question.TERM, Question.SHORT, Question.ESSAY, Question.CASE};
        for (int i = 0; i < types.length; i++) {
            check(QuestionBank.getByType(types[i]).size() == expectedTypeCounts[i],
                    "题型数量不匹配: " + types[i]);
        }

        List<Question> all = QuestionBank.getAll();
        for (int i = 0; i < all.size(); i++) {
            Question question = all.get(i);
            check(question.id == i + 1, "ID 必须连续且从 1 开始");
            check(QuestionBank.byId(question.id) == question, "ID 索引应返回同一对象");
            check(question.stem != null && !question.stem.isEmpty(), "题干不能为空: " + question.id);
            check(question.chapter != null && question.disease != null, "分类不能为空");
            check(ALLOWED_DISEASES.contains(question.disease), "发现范围外病种: " + question.id);
            check(question.typeCode >= 0 && question.typeCode <= 7, "题型代码无效");
            if (question.typeCode == Question.T_SINGLE) {
                check(question.options.length == 4, "单选题应有四个选项");
                check(question.answer >= 0 && question.answer < 4, "单选答案越界");
            } else if (question.typeCode == Question.T_MULTI) {
                check(question.options.length == 5, "多选题应有五个选项");
                check(question.answersMask != 0, "多选答案不能为空");
            } else if (question.typeCode == Question.T_JUDGE) {
                check("√".equals(question.judgeAnswer) || "×".equals(question.judgeAnswer),
                        "判断题答案无效");
            }
        }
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

        Question correctedTreatment = QuestionBank.byId(791);
        Question correctedPrescription = QuestionBank.byId(792);
        Question correctedOption = QuestionBank.byId(1639);
        check(correctedTreatment.stem.endsWith("其治法是")
                && !correctedTreatment.stem.contains("辨证应属其治法是"), "第 791 题题干粘连修复");
        check(correctedPrescription.stem.endsWith("治疗方选")
                && !correctedPrescription.stem.contains("辨证应属治疗方选"), "第 792 题题干粘连修复");
        check("生脉地黄汤".equals(correctedOption.options[correctedOption.answer])
                && "越鞠丸合化积丸加减".equals(correctedOption.options[3]), "第 1639 题选项修复");

        Set<String> selected = new LinkedHashSet<>(Arrays.asList("1778", "bad", "2", "0", "42", "2"));
        List<Question> collected = QuestionBank.collectByIds(selected);
        check(collected.size() == 3, "收藏/错题筛选应去重并忽略非法 ID");
        check(collected.get(0).id == 2 && collected.get(1).id == 42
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
