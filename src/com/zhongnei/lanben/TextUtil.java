package com.zhongnei.lanben;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextUtil {
    private static final Pattern STRUCT_HEAD = Pattern.compile("^\\s*([①-⑳]|[0-9]{1,2}\\s*[.、）)]|诊断[：:]|证候类型[：:]|审证求机[：:]|证机概要[：:]|临床表现[：:]|治法[：:]|方剂[：:]|代表方[：:]|常用药[：:]|药物[：:]|调护[：:]|参考答案[：:]|空\\s*[0-9]{1,2}\\s*[：:]|附[：:]|按[：:]|[【〔])");
    private static final Pattern INLINE_STRUCT = Pattern.compile("(?<=[。！？；：])\\s*(?=[①-⑳]|诊断[：:]|证候类型[：:]|审证求机[：:]|证机概要[：:]|临床表现[：:]|治法[：:]|方剂[：:]|代表方[：:]|常用药[：:]|药物[：:]|调护[：:]|参考答案[：:])");

    private TextUtil() {
    }

    private static boolean isAsciiWordChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
    }

    private static boolean isAlreadyClean(String str) {
        int i;
        int length = str.length();
        if (length == 0) {
            return true;
        }
        if (str.charAt(0) == ' ' || str.charAt(length - 1) == ' ') {
            return false;
        }
        for (int i2 = 0; i2 < length; i2++) {
            char cCharAt = str.charAt(i2);
            if (cCharAt == '\n' || cCharAt == '\r' || cCharAt == '\t' || cCharAt == 11 || cCharAt == '\f' || cCharAt == 160 || cCharAt == 12288 || cCharAt == 8203 || cCharAt == 8204 || cCharAt == 8205 || cCharAt == 65279) {
                return false;
            }
            if ((cCharAt == ' ' && (i = i2 + 1) < length && str.charAt(i) == ' ') || cCharAt == 65306 || cCharAt == ':') {
                return false;
            }
        }
        return true;
    }

    public static String normalize(String str) {
        if (str == null) {
            return "";
        }
        if (isAlreadyClean(str)) {
            return str;
        }
        String strReplace = str.replace("\r\n", "\n").replace('\r', '\n');
        String[] strArrSplit = strReplace.split("\n", -1);
        StringBuilder sb = new StringBuilder(strReplace.length());
        for (String str2 : strArrSplit) {
            String strTrim = stripInvisible(str2).trim();
            if (!strTrim.isEmpty()) {
                if (sb.length() == 0) {
                    sb.append(strTrim);
                } else if (STRUCT_HEAD.matcher(strTrim).find()) {
                    sb.append('\n').append(strTrim);
                } else {
                    if (isAsciiWordChar(sb.charAt(sb.length() - 1)) && isAsciiWordChar(strTrim.charAt(0))) {
                        sb.append(' ');
                    }
                    sb.append(strTrim);
                }
            }
        }
        return tidy(sb.toString());
    }

    public static String[] normalizeAll(String[] strArr) {
        if (strArr == null) {
            return new String[0];
        }
        String[] strArr2 = new String[strArr.length];
        for (int i = 0; i < strArr.length; i++) {
            strArr2[i] = normalize(strArr[i]);
        }
        return strArr2;
    }

    private static String tidy(String str) {
        StringBuilder sb = new StringBuilder(str.length());
        for (String str2 : str.split("\n", -1)) {
            String strTrim = collapseSpaces(str2).trim();
            if (!strTrim.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(strTrim);
            }
        }
        String string = sb.toString();
        Matcher matcher = INLINE_STRUCT.matcher(string);
        StringBuffer stringBuffer = new StringBuffer(string.length() + 16);
        while (matcher.find()) {
            matcher.appendReplacement(stringBuffer, "\n");
        }
        matcher.appendTail(stringBuffer);
        return stringBuffer.toString().replaceAll("\n{2,}", "\n").trim();
    }

    private static String collapseSpaces(String str) {
        StringBuilder result = null;
        boolean previousWasSpace = false;
        int length = str.length();
        for (int i = 0; i < length; i++) {
            char c = str.charAt(i);
            if (c == ' ') {
                if (previousWasSpace) {
                    if (result == null) {
                        result = new StringBuilder(length);
                        result.append(str, 0, i);
                    }
                } else if (result != null) {
                    result.append(c);
                }
                previousWasSpace = true;
            } else {
                if (result != null) {
                    result.append(c);
                }
                previousWasSpace = false;
            }
        }
        return result == null ? str : result.toString();
    }

    private static String stripInvisible(String str) {
        StringBuilder result = null;
        int length = str.length();
        for (int i = 0; i < length; i++) {
            char c = str.charAt(i);
            char replacement = 0;
            boolean changed = true;
            if (c == '\t' || c == 11 || c == '\f' || c == 160 || c == 12288) {
                replacement = ' ';
            } else if (c != 8203 && c != 8204 && c != 8205 && c != 65279) {
                changed = false;
            }

            if (!changed) {
                if (result != null) {
                    result.append(c);
                }
                continue;
            }
            if (result == null) {
                result = new StringBuilder(length);
                result.append(str, 0, i);
            }
            if (replacement != 0) {
                result.append(replacement);
            }
        }
        return result == null ? str : result.toString();
    }
}
