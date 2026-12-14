package com.zhongnei.lanben;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.util.HashMap;
import java.util.Map;

/** Regression tests and an optional before/after benchmark for the detailed TSV parser. */
public final class DetailedAnalysisParserTest {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            throw new IllegalArgumentException("Pass assets/detailed_analysis.tsv as the first argument");
        }
        testEscapesAndValidation();
        Map<Integer, String> actual;
        Map<Integer, String> legacy;
        try (Reader reader = new InputStreamReader(new FileInputStream(args[0]), "UTF-8")) {
            actual = DetailedAnalysisParser.parse(reader, QuestionBank.size());
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(args[0]), "UTF-8")) {
            legacy = legacyParse(reader, QuestionBank.size());
        }
        check(actual != null, "真实详细解析必须完整加载");
        check(actual.equals(legacy), "优化解析器必须与旧算法逐条一致");
        check(actual.size() == 1671, "详细解析数量");
        for (int id = 1; id <= 1671; id++) {
            String value = actual.get(id);
            check(value != null && !value.isEmpty(), "详细解析缺失: " + id);
        }
        verifyContentConsistency(actual);
        System.out.println("Detailed analysis parser tests passed (" + assertions + " assertions).");

        if (args.length > 1 && "--benchmark".equals(args[1])) {
            benchmark(args[0]);
        }
    }

    private static void verifyContentConsistency(Map<Integer, String> details) {
        for (Question question : QuestionBank.getAll()) {
            String detail = details.get(question.id);
            if (question.typeCode == Question.T_SINGLE) {
                String header = "正确答案：" + (char) ('A' + question.answer)
                        + "「" + question.options[question.answer] + "」";
                check(detail.contains(header), "单选详细解析答案错位: " + question.id);
                for (int i = 0; i < question.options.length; i++) {
                    String label = (char) ('A' + i) + "「" + question.options[i] + "」";
                    check(detail.contains(label), "单选详细解析选项错位: " + question.id + "/" + i);
                }
            } else if (question.typeCode == Question.T_MULTI) {
                StringBuilder header = new StringBuilder("正确答案：");
                for (int i = 0; i < question.answers.length; i++) {
                    if (i != 0) header.append('、');
                    int index = question.answers[i];
                    header.append((char) ('A' + index)).append('「')
                            .append(question.options[index]).append('」');
                }
                check(detail.contains(header.toString()), "多选详细解析答案错位: " + question.id);
                for (int i = 0; i < question.options.length; i++) {
                    String label = (char) ('A' + i) + "「" + question.options[i] + "」";
                    check(detail.contains(label), "多选详细解析选项错位: " + question.id + "/" + i);
                }
            } else if (question.typeCode == Question.T_JUDGE) {
                check(detail.contains("正确答案：" + question.judgeAnswer),
                        "判断详细解析答案错位: " + question.id);
            } else if (question.typeCode == Question.T_BLANK) {
                for (int i = 0; i < question.blanks.length; i++) {
                    check(detail.contains("空" + (i + 1) + "：" + question.blanks[i]),
                            "填空详细解析答案错位: " + question.id + "/" + i);
                }
            }
        }
        check(details.get(791).contains(QuestionBank.byId(791).stem)
                && !details.get(791).contains("辨证应属其治法是"), "第 791 题详细解析同步");
        check(details.get(792).contains(QuestionBank.byId(792).stem)
                && !details.get(792).contains("辨证应属治疗方选"), "第 792 题详细解析同步");
        check(details.get(1639).contains("D「越鞠丸合化积丸加减」")
                && !details.get(1639).contains("D「十全大补丸」"), "第 1639 题详细解析同步");
    }

    private static void testEscapesAndValidation() throws Exception {
        String plain = "没有转义的文本";
        check("没有转义的文本".equals(DetailedAnalysisParser.unescape(plain)), "无转义文本保持原内容");
        check("a\nb".equals(DetailedAnalysisParser.unescape("a\\nb")), "换行反转义");
        check("a\rb\tc".equals(DetailedAnalysisParser.unescape("a\\rb\\tc")), "回车与制表符");
        check("a\\b".equals(DetailedAnalysisParser.unescape("a\\\\b")), "反斜杠");
        check("ax".equals(DetailedAnalysisParser.unescape("a\\x")), "未知转义保持旧行为");
        check("a\\".equals(DetailedAnalysisParser.unescape("a\\")), "末尾反斜杠");

        Map<Integer, String> sample = DetailedAnalysisParser.parse(
                new StringReader("ignored\n1\t甲\\n乙\n2\t丙\n"), 2);
        check(sample != null && sample.size() == 2, "样例解析");
        check("甲\n乙".equals(sample.get(1)) && "丙".equals(sample.get(2)), "样例内容");
        check(DetailedAnalysisParser.parse(new StringReader("x\t甲\n"), 1) == null, "非法 ID 应失败");
        check(DetailedAnalysisParser.parse(new StringReader("999999999999\t甲\n"), 1) == null,
                "ID 溢出应失败");
        check(DetailedAnalysisParser.parse(new StringReader("1\t甲\n"), 2) == null,
                "不完整数据应失败");
    }

    private static void benchmark(String path) throws Exception {
        // Warm both implementations and alternate their order to reduce JIT/thermal bias.
        for (int i = 0; i < 4; i++) {
            runOptimized(path);
            runLegacy(path);
        }
        long optimizedNanos = 0L;
        long legacyNanos = 0L;
        int rounds = 24;
        for (int i = 0; i < rounds; i++) {
            if ((i & 1) == 0) {
                long start = System.nanoTime();
                runOptimized(path);
                long middle = System.nanoTime();
                runLegacy(path);
                long end = System.nanoTime();
                optimizedNanos += middle - start;
                legacyNanos += end - middle;
            } else {
                long start = System.nanoTime();
                runLegacy(path);
                long middle = System.nanoTime();
                runOptimized(path);
                long end = System.nanoTime();
                legacyNanos += middle - start;
                optimizedNanos += end - middle;
            }
        }
        System.out.printf("detailed_parse optimized_ms=%.3f legacy_ms=%.3f speedup=%.2fx%n",
                optimizedNanos / (rounds * 1_000_000.0), legacyNanos / (rounds * 1_000_000.0),
                (double) legacyNanos / optimizedNanos);
    }

    private static void runOptimized(String path) throws Exception {
        try (Reader reader = new InputStreamReader(new FileInputStream(path), "UTF-8")) {
            if (DetailedAnalysisParser.parse(reader, 1671) == null) {
                throw new AssertionError("Optimized parser failed");
            }
        }
    }

    private static void runLegacy(String path) throws Exception {
        try (Reader reader = new InputStreamReader(new FileInputStream(path), "UTF-8")) {
            if (legacyParse(reader, 1671) == null) {
                throw new AssertionError("Legacy parser failed");
            }
        }
    }

    private static Map<Integer, String> legacyParse(Reader input, int expectedCount) throws Exception {
        BufferedReader reader = new BufferedReader(input, 8192);
        Map<Integer, String> result = new HashMap<>(2048);
        String line;
        while ((line = reader.readLine()) != null) {
            int separator = line.indexOf('\t');
            if (separator > 0) {
                int id;
                try {
                    id = Integer.parseInt(line.substring(0, separator));
                } catch (NumberFormatException error) {
                    return null;
                }
                String value = legacyUnescape(line.substring(separator + 1));
                if (!value.isEmpty()) {
                    result.put(id, value);
                }
            }
        }
        return result.size() == expectedCount ? result : null;
    }

    private static String legacyUnescape(String value) {
        StringBuilder result = new StringBuilder(value.length());
        int i = 0;
        while (i < value.length()) {
            char c = value.charAt(i);
            if (c != '\\' || i + 1 >= value.length()) {
                result.append(c);
            } else {
                int next = i + 1;
                char escaped = value.charAt(next);
                switch (escaped) {
                    case '\\': result.append('\\'); break;
                    case 'n': result.append('\n'); break;
                    case 'r': result.append('\r'); break;
                    case 't': result.append('\t'); break;
                    default: result.append(escaped); break;
                }
                i = next;
            }
            i++;
        }
        return result.toString();
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
