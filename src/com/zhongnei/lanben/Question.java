package com.zhongnei.lanben;

public class Question {
    public static final String BLANK = "blank";
    public static final String CASE = "case";
    public static final String ESSAY = "essay";
    public static final String JUDGE = "judge";
    public static final String MULTI = "multi";
    public static final String SHORT = "short";
    public static final String SINGLE = "single";
    public static final String TERM = "term";
    public static final int T_BLANK = 3;
    public static final int T_CASE = 7;
    public static final int T_ESSAY = 6;
    public static final int T_JUDGE = 2;
    public static final int T_MULTI = 1;
    public static final int T_OTHER = -1;
    public static final int T_SHORT = 5;
    public static final int T_SINGLE = 0;
    public static final int T_TERM = 4;
    public final String analysis;
    public final int answer;
    public final int[] answers;
    public final int answersMask;
    public final String[] blanks;
    public final String chapter;
    public final int difficulty;
    public final String disease;
    public int id;
    public final String judgeAnswer;
    public final boolean objective;
    public final String[] options;
    public final String reference;
    public final String stem;
    public final String type;
    public final int typeCode;
    public final String typeLabel;

    public Question(int i, String str, String str2, String str3, String str4, String str5, String str6, int i2, String str7, int i3) {
        this(i, str, str, SINGLE, str2, new String[]{str3, str4, str5, str6}, i2, null, null, null, null, str7, i3);
    }

    public Question(int i, String str, String str2, String str3, String str4, String[] strArr, int i2, int[] iArr, String str5, String[] strArr2, String str6, String str7, int i3) {
        this.id = i;
        this.chapter = str;
        this.disease = str2 != null ? str2 : str;
        this.type = str3;
        int iCodeOf = codeOf(str3);
        this.typeCode = iCodeOf;
        this.typeLabel = labelOf(iCodeOf);
        this.objective = iCodeOf == 0 || iCodeOf == 1 || iCodeOf == 2;
        this.stem = TextUtil.normalize(str4);
        this.options = TextUtil.normalizeAll(strArr);
        this.answer = i2;
        iArr = iArr == null ? new int[0] : iArr;
        this.answers = iArr;
        int i4 = 0;
        for (int i5 : iArr) {
            if (i5 >= 0 && i5 < 31) {
                i4 |= 1 << i5;
            }
        }
        this.answersMask = i4;
        this.judgeAnswer = str5 == null ? "" : str5.trim();
        this.blanks = TextUtil.normalizeAll(strArr2);
        this.reference = TextUtil.normalize(str6);
        this.analysis = TextUtil.normalize(str7);
        this.difficulty = i3;
    }

    public static int codeOf(String str) {
        if (SINGLE.equals(str)) {
            return 0;
        }
        if (MULTI.equals(str)) {
            return 1;
        }
        if (JUDGE.equals(str)) {
            return 2;
        }
        if (BLANK.equals(str)) {
            return 3;
        }
        if (TERM.equals(str)) {
            return 4;
        }
        if (SHORT.equals(str)) {
            return 5;
        }
        if (ESSAY.equals(str)) {
            return 6;
        }
        return CASE.equals(str) ? 7 : -1;
    }

    public static String labelOf(int i) {
        switch (i) {
            case T_SINGLE:
                return "单选题";
            case 1:
                return "多选题";
            case 2:
                return "判断题";
            case 3:
                return "填空题";
            case T_TERM:
                return "名词解释";
            case T_SHORT:
                return "简答题";
            case T_ESSAY:
                return "问答题";
            case T_CASE:
                return "病案分析";
            default:
                return "题目";
        }
    }

    public boolean isObjective() {
        return this.objective;
    }

    public String typeName() {
        return this.typeLabel;
    }
}
