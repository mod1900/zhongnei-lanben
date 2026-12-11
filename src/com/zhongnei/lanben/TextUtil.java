package com.zhongnei.lanben;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 题库文本清洗工具。
 *
 * 题库来自 PDF 提取，参考答案里残留大量"按纸面行宽强制折行"的硬换行
 * （每行约 26 字就断开），在手机窄屏上会二次折行，表现为文字被切碎、展示不全。
 * 这里在题目载入时统一清洗：
 *   1. 合并 PDF 硬折行（保留 ①②③、诊断：、治法： 等结构性换行）；
 *   2. 在句末标点后遇到结构化标记时重新断行，保证长答案层次清晰；
 *   3. 清除制表符、不间断空格、零宽字符等不可见字符。
 *
 * 纯 Java 实现，不依赖 Android，可离线校验。
 */
public final class TextUtil {

    private TextUtil() {}

    /** 结构化行首标记：这些内容必须另起一行 */
    private static final Pattern STRUCT_HEAD = Pattern.compile(
            "^\\s*("
            + "[①-⑳]"
            + "|[0-9]{1,2}\\s*[.、）)]"
            + "|诊断[：:]"
            + "|证候类型[：:]"
            + "|审证求机[：:]"
            + "|证机概要[：:]"
            + "|临床表现[：:]"
            + "|治法[：:]"
            + "|方剂[：:]"
            + "|代表方[：:]"
            + "|常用药[：:]"
            + "|药物[：:]"
            + "|调护[：:]"
            + "|参考答案[：:]"
            + "|空\\s*[0-9]{1,2}\\s*[：:]"
            + "|附[：:]"
            + "|按[：:]"
            + "|[【〔]"
            + ")");

    /** 句中出现的结构化标记：在其前面补一个换行 */
    private static final Pattern INLINE_STRUCT = Pattern.compile(
            "(?<=[。！？；：])\\s*(?="
            + "[①-⑳]"
            + "|诊断[：:]"
            + "|证候类型[：:]"
            + "|审证求机[：:]"
            + "|证机概要[：:]"
            + "|临床表现[：:]"
            + "|治法[：:]"
            + "|方剂[：:]"
            + "|代表方[：:]"
            + "|常用药[：:]"
            + "|药物[：:]"
            + "|调护[：:]"
            + "|参考答案[：:]"
            + ")");

    private static boolean isAsciiWordChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
    }

    /** 清洗单段文本：合并硬折行 + 保留结构换行 + 去不可见字符 */
    public static String normalize(String raw) {
        if (raw == null) return "";
        String s = raw.replace("\r\n", "\n").replace('\r', '\n');

        String[] lines = s.split("\n", -1);
        StringBuilder out = new StringBuilder(s.length());
        for (String line : lines) {
            String t = stripInvisible(line).trim();
            if (t.isEmpty()) continue;
            if (out.length() == 0) {
                out.append(t);
                continue;
            }
            boolean startsStruct = STRUCT_HEAD.matcher(t).find();
            if (startsStruct) {
                out.append('\n').append(t);
            } else {
                // 合并 PDF 硬折行：中文直接相接，英文/数字之间补空格
                char prev = out.charAt(out.length() - 1);
                if (isAsciiWordChar(prev) && isAsciiWordChar(t.charAt(0))) out.append(' ');
                out.append(t);
            }
        }
        return tidy(out.toString());
    }

    /** 清洗数组（选项 / 填空答案） */
    public static String[] normalizeAll(String[] raw) {
        if (raw == null) return new String[0];
        String[] r = new String[raw.length];
        for (int i = 0; i < raw.length; i++) r[i] = normalize(raw[i]);
        return r;
    }

    /** 整理：压缩多余空白、补结构换行、去掉行首行尾空格 */
    private static String tidy(String s) {
        StringBuilder b = new StringBuilder(s.length());
        String[] lines = s.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String t = collapseSpaces(lines[i]).trim();
            if (t.isEmpty()) continue;
            if (b.length() > 0) b.append('\n');
            b.append(t);
        }
        String joined = b.toString();
        // 句末标点后紧跟结构化标记时补换行
        Matcher m = INLINE_STRUCT.matcher(joined);
        StringBuffer sb = new StringBuffer(joined.length() + 16);
        while (m.find()) {
            m.appendReplacement(sb, "\n");
        }
        m.appendTail(sb);
        return sb.toString().replaceAll("\n{2,}", "\n").trim();
    }

    private static String collapseSpaces(String s) {
        StringBuilder b = new StringBuilder(s.length());
        boolean prevSpace = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ' ') {
                if (!prevSpace) b.append(c);
                prevSpace = true;
            } else {
                b.append(c);
                prevSpace = false;
            }
        }
        return b.toString();
    }

    private static String stripInvisible(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\t' || c == '\u000B' || c == '\u000C') { b.append(' '); continue; }
            if (c == '\u00A0' || c == '\u3000') { b.append(' '); continue; }
            if (c == '\u200B' || c == '\u200C' || c == '\u200D' || c == '\uFEFF') continue;
            b.append(c);
        }
        return b.toString();
    }
}
