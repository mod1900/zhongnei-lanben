package com.zhongnei.lanben;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Arrays;

public final class QuizSessionStore {
    private static final char[] HEX = "0123456789abcdef".toCharArray();
    private static final String KEY_ACTIVE = "active";
    private static final String KEY_ANSWERED = "answered";
    private static final String KEY_CHAPTER = "chapter";
    private static final String KEY_CORRECT = "correct";
    private static final String KEY_CORRECT_IN_SESSION = "correct_in_session";
    private static final String KEY_COUNT = "count";
    private static final String KEY_DISEASE = "disease";
    private static final String KEY_DONE = "done";
    private static final String KEY_IDS = "ids";
    private static final String KEY_INDEX = "index";
    private static final String KEY_JUDGE = "judge";
    private static final String KEY_MODE = "mode";
    private static final String KEY_MULTI = "multi";
    private static final String KEY_SAVED_AT = "saved_at";
    private static final String KEY_SESSION_ID = "session_id";
    private static final String KEY_SINGLE = "single";
    private static final String KEY_TYPE = "question_type";
    private static final String KEY_VERSION = "version";
    private static final String PREF = "zhongnei_lanben_quiz_session";
    private static final int VERSION = 2;

    public static final class Session {
        public boolean[] correct;
        public int correctInSession;
        public boolean[] done;
        public int[] ids;
        public int index;
        public String[] selJudge;
        public int[] selMulti;
        public int[] selSingle;
        public String sessionId = "";
        public String mode = "";
        public String chapter = "";
        public String disease = "";
        public String questionType = "";
    }

    private QuizSessionStore() {
    }

    public static final class Summary {
        public final int answered;
        public final String chapter;
        public final String disease;
        public final int index;
        public final String mode;
        public final String questionType;
        public final long savedAt;
        public final String sessionId;
        public final int total;

        Summary(String str, String str2, String str3, String str4, String str5, int i, int i2, int i3, long j) {
            this.sessionId = str;
            this.mode = str2;
            this.chapter = str3;
            this.disease = str4;
            this.questionType = str5;
            this.index = i;
            this.total = i2;
            this.answered = i3;
            this.savedAt = j;
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF, 0);
    }

    public static void saveOrder(Context context, String str, String str2, String str3, String str4, String str5, int[] iArr) {
        if (iArr == null || iArr.length == 0) {
            return;
        }
        SharedPreferences.Editor editorClear = prefs(context).edit().clear();
        editorClear.putBoolean(KEY_ACTIVE, true);
        editorClear.putInt(KEY_VERSION, 2);
        editorClear.putString(KEY_SESSION_ID, safe(str));
        editorClear.putString("mode", safe(str2));
        editorClear.putString("chapter", safe(str3));
        editorClear.putString("disease", safe(str4));
        editorClear.putString("question_type", safe(str5));
        editorClear.putInt(KEY_COUNT, iArr.length);
        editorClear.putString(KEY_IDS, encodeIds(iArr));
        editorClear.putInt(KEY_INDEX, 0);
        editorClear.putInt(KEY_CORRECT_IN_SESSION, 0);
        editorClear.putInt(KEY_ANSWERED, 0);
        editorClear.putString(KEY_DONE, "");
        editorClear.putString(KEY_CORRECT, "");
        editorClear.putString("single", "");
        editorClear.putString("multi", "");
        editorClear.putString("judge", "");
        editorClear.putLong(KEY_SAVED_AT, System.currentTimeMillis());
        editorClear.apply();
    }

    public static void savePosition(Context context, int index, int correctInSession) {
        SharedPreferences preferences = prefs(context);
        if (!preferences.getBoolean(KEY_ACTIVE, false)) {
            return;
        }
        int count = preferences.getInt(KEY_COUNT, 0);
        if (count <= 0) {
            return;
        }
        int safeIndex = clamp(index, 0, count - 1);
        int safeCorrect = clamp(correctInSession, 0, count);
        if (preferences.getInt(KEY_INDEX, -1) == safeIndex
                && preferences.getInt(KEY_CORRECT_IN_SESSION, -1) == safeCorrect) {
            return;
        }
        preferences.edit()
                .putInt(KEY_INDEX, safeIndex)
                .putInt(KEY_CORRECT_IN_SESSION, safeCorrect)
                .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                .apply();
    }

    public static void saveProgress(Context context, int i, int i2, boolean[] zArr, boolean[] zArr2, int[] iArr, int[] iArr2, String[] strArr) {
        int length = zArr == null ? 0 : zArr.length;
        if (length == 0) {
            return;
        }
        SharedPreferences preferences = prefs(context);
        // 与 savePosition 一致：会话已被清除时不再回写，避免重新制造一份“未激活”的残档。
        if (!preferences.getBoolean(KEY_ACTIVE, false) || preferences.getInt(KEY_COUNT, 0) != length) {
            return;
        }
        int i3 = 0;
        for (boolean z : zArr) {
            if (z) {
                i3++;
            }
        }
        SharedPreferences.Editor editorEdit = prefs(context).edit();
        editorEdit.putInt(KEY_INDEX, clamp(i, 0, length - 1));
        editorEdit.putInt(KEY_CORRECT_IN_SESSION, clamp(i2, 0, length));
        editorEdit.putInt(KEY_ANSWERED, i3);
        editorEdit.putString(KEY_DONE, encodeBits(zArr));
        editorEdit.putString(KEY_CORRECT, encodeBits(zArr2));
        editorEdit.putString("single", encodeSparse(iArr, -1));
        editorEdit.putString("multi", encodeSparse(iArr2, 0));
        editorEdit.putString("judge", encodeJudge(strArr));
        editorEdit.putLong(KEY_SAVED_AT, System.currentTimeMillis());
        editorEdit.apply();
    }

    public static Session load(Context context) throws NumberFormatException {
        SharedPreferences sharedPreferencesPrefs = prefs(context);
        if (!sharedPreferencesPrefs.getBoolean(KEY_ACTIVE, false) || sharedPreferencesPrefs.getInt(KEY_VERSION, 0) != 2) {
            return null;
        }
        int i = sharedPreferencesPrefs.getInt(KEY_COUNT, 0);
        if (i <= 0) {
            return invalid(context);
        }
        int[] iArrDecodeIds = decodeIds(sharedPreferencesPrefs.getString(KEY_IDS, null), i);
        boolean[] zArrDecodeBits = decodeBits(sharedPreferencesPrefs.getString(KEY_DONE, ""), i);
        boolean[] zArrDecodeBits2 = decodeBits(sharedPreferencesPrefs.getString(KEY_CORRECT, ""), i);
        int[] iArrDecodeSparse = decodeSparse(sharedPreferencesPrefs.getString("single", ""), i, -1, 0, 4);
        int[] iArrDecodeSparse2 = decodeSparse(sharedPreferencesPrefs.getString("multi", ""), i, 0, 0, 31);
        String[] strArrDecodeJudge = decodeJudge(sharedPreferencesPrefs.getString("judge", ""), i);
        if (iArrDecodeIds == null || zArrDecodeBits == null || zArrDecodeBits2 == null || iArrDecodeSparse == null || iArrDecodeSparse2 == null || strArrDecodeJudge == null) {
            return invalid(context);
        }
        Session session = new Session();
        session.sessionId = sharedPreferencesPrefs.getString(KEY_SESSION_ID, "");
        if (session.sessionId.isEmpty()) {
            return invalid(context);
        }
        session.mode = sharedPreferencesPrefs.getString("mode", "");
        session.chapter = sharedPreferencesPrefs.getString("chapter", "");
        session.disease = sharedPreferencesPrefs.getString("disease", "");
        session.questionType = sharedPreferencesPrefs.getString("question_type", "");
        session.ids = iArrDecodeIds;
        session.done = zArrDecodeBits;
        session.correct = zArrDecodeBits2;
        session.selSingle = iArrDecodeSparse;
        session.selMulti = iArrDecodeSparse2;
        session.selJudge = strArrDecodeJudge;
        session.index = clamp(sharedPreferencesPrefs.getInt(KEY_INDEX, 0), 0, i - 1);
        session.correctInSession = clamp(sharedPreferencesPrefs.getInt(KEY_CORRECT_IN_SESSION, 0), 0, i);
        return session;
    }

    public static Summary summary(Context context) {
        SharedPreferences sharedPreferencesPrefs = prefs(context);
        if (!sharedPreferencesPrefs.getBoolean(KEY_ACTIVE, false) || sharedPreferencesPrefs.getInt(KEY_VERSION, 0) != 2) {
            return null;
        }
        int i = sharedPreferencesPrefs.getInt(KEY_COUNT, 0);
        String string = sharedPreferencesPrefs.getString(KEY_SESSION_ID, "");
        if (i <= 0 || string.isEmpty()) {
            return null;
        }
        return new Summary(string, sharedPreferencesPrefs.getString("mode", ""), sharedPreferencesPrefs.getString("chapter", ""), sharedPreferencesPrefs.getString("disease", ""), sharedPreferencesPrefs.getString("question_type", ""), clamp(sharedPreferencesPrefs.getInt(KEY_INDEX, 0), 0, i - 1), i, clamp(sharedPreferencesPrefs.getInt(KEY_ANSWERED, 0), 0, i), sharedPreferencesPrefs.getLong(KEY_SAVED_AT, 0L));
    }

    /**
     * 题库按考试题型裁剪后，若上次答题会话包含已删除题目则直接清除，
     * 避免首页“继续上次答题”停留在无法恢复的旧会话上。
     */
    public static void pruneMissingQuestions(Context context) {
        SharedPreferences sharedPreferences = prefs(context);
        if (!sharedPreferences.getBoolean(KEY_ACTIVE, false) || sharedPreferences.getInt(KEY_VERSION, 0) != 2) {
            return;
        }
        int count = sharedPreferences.getInt(KEY_COUNT, 0);
        String ids = sharedPreferences.getString(KEY_IDS, null);
        if (count <= 0 || ids == null) {
            clear(context);
            return;
        }
        String[] parts = ids.split(",", -1);
        if (parts.length != count) {
            clear(context);
            return;
        }
        for (String part : parts) {
            try {
                if (QuestionBank.byId(Integer.parseInt(part)) == null) {
                    clear(context);
                    return;
                }
            } catch (NumberFormatException error) {
                clear(context);
                return;
            }
        }
    }

    public static void clear(Context context) {
        prefs(context).edit().clear().apply();
    }

    private static Session invalid(Context context) {
        clear(context);
        return null;
    }

    private static String safe(String str) {
        return str == null ? "" : str;
    }

    private static int clamp(int i, int i2, int i3) {
        return Math.max(i2, Math.min(i3, i));
    }

    static String encodeIds(int[] iArr) {
        StringBuilder sb = new StringBuilder(iArr.length * 5);
        for (int i = 0; i < iArr.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(iArr[i]);
        }
        return sb.toString();
    }

    static int[] decodeIds(String str, int i) throws NumberFormatException {
        if (str == null || str.isEmpty()) {
            return null;
        }
        String[] strArrSplit = str.split(",", -1);
        if (strArrSplit.length != i) {
            return null;
        }
        int[] iArr = new int[i];
        for (int i2 = 0; i2 < i; i2++) {
            try {
                int i3 = Integer.parseInt(strArrSplit[i2]);
                iArr[i2] = i3;
                if (i3 <= 0) {
                    return null;
                }
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return iArr;
    }

    static String encodeBits(boolean[] zArr) {
        if (zArr == null) {
            return "";
        }
        int length = zArr.length;
        int i = (length + 3) / 4;
        char[] cArr = new char[i];
        for (int i2 = 0; i2 < length; i2++) {
            if (zArr[i2]) {
                int i3 = i2 >> 2;
                cArr[i3] = (char) (cArr[i3] | ((char) (1 << (i2 & 3))));
            }
        }
        for (int i4 = 0; i4 < i; i4++) {
            cArr[i4] = HEX[cArr[i4]];
        }
        return new String(cArr);
    }

    static boolean[] decodeBits(String str, int i) {
        boolean[] zArr = new boolean[i];
        if (str == null || str.isEmpty()) {
            return zArr;
        }
        if (str.length() != (i + 3) / 4) {
            return null;
        }
        for (int i2 = 0; i2 < str.length(); i2++) {
            int iDigit = Character.digit(str.charAt(i2), 16);
            if (iDigit < 0) {
                return null;
            }
            for (int i3 = 0; i3 < 4; i3++) {
                int i4 = (i2 << 2) + i3;
                if (i4 < i && ((1 << i3) & iDigit) != 0) {
                    zArr[i4] = true;
                }
            }
        }
        return zArr;
    }

    static String encodeSparse(int[] iArr, int i) {
        if (iArr == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i2 = 0; i2 < iArr.length; i2++) {
            if (iArr[i2] != i) {
                if (sb.length() > 0) {
                    sb.append(';');
                }
                sb.append(i2).append(':').append(iArr[i2]);
            }
        }
        return sb.toString();
    }

    static int[] decodeSparse(String str, int i, int i2, int i3, int i4) throws NumberFormatException {
        int iIndexOf;
        int[] iArr = new int[i];
        Arrays.fill(iArr, i2);
        if (str == null || str.isEmpty()) {
            return iArr;
        }
        for (String str2 : str.split(";", -1)) {
            if (str2.isEmpty() || (iIndexOf = str2.indexOf(58)) <= 0) {
                return null;
            }
            try {
                int i5 = Integer.parseInt(str2.substring(0, iIndexOf));
                int i6 = Integer.parseInt(str2.substring(iIndexOf + 1));
                if (i5 < 0 || i5 >= i || i6 < i3 || i6 > i4) {
                    return null;
                }
                iArr[i5] = i6;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return iArr;
    }

    static String encodeJudge(String[] strArr) {
        if (strArr == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < strArr.length; i++) {
            int i2 = "√".equals(strArr[i]) ? 1 : "×".equals(strArr[i]) ? 2 : 0;
            if (i2 != 0) {
                if (sb.length() > 0) {
                    sb.append(';');
                }
                sb.append(i).append(':').append(i2);
            }
        }
        return sb.toString();
    }

    static String[] decodeJudge(String str, int i) throws NumberFormatException {
        int iIndexOf;
        String[] strArr = new String[i];
        Arrays.fill(strArr, "");
        if (str == null || str.isEmpty()) {
            return strArr;
        }
        for (String str2 : str.split(";", -1)) {
            if (str2.isEmpty() || (iIndexOf = str2.indexOf(58)) <= 0) {
                return null;
            }
            try {
                int i2 = Integer.parseInt(str2.substring(0, iIndexOf));
                int i3 = Integer.parseInt(str2.substring(iIndexOf + 1));
                if (i2 < 0 || i2 >= i || (i3 != 1 && i3 != 2)) {
                    return null;
                }
                strArr[i2] = i3 == 1 ? "√" : "×";
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return strArr;
    }
}
