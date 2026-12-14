package com.zhongnei.lanben;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * 本地存储与进度存档的源码级回归测试。
 * 约束三件事：不写没人读的历史键、不把可变的集合直接交给 SharedPreferences、
 * 会话被清除后不再回写残档。
 */
public final class PersistenceAuditTest {

    private static int assertions;

    public static void main(String[] args) throws Exception {
        String store = read("src/com/zhongnei/lanben/Store.java");
        check(!store.contains("putBoolean(\"done_\""), "Store 不应再写无人读取的 done_<id> 键");
        check(!store.contains("putBoolean(\"wrong_\""), "Store 不应再写无人读取的 wrong_<id> 键");
        check(store.contains("putStringSet(\"done_set\", copyOf("), "done_set 必须写入副本");
        check(store.contains("putStringSet(\"wrong_set\", copyOf("), "wrong_set 必须写入副本");
        check(store.contains("putStringSet(\"fav_set\", copyOf("), "fav_set 必须写入副本");
        check(store.contains("private static Set<String> copyOf("), "必须存在集合副本工具方法");

        String session = read("src/com/zhongnei/lanben/QuizSessionStore.java");
        int saveProgress = session.indexOf("public static void saveProgress(");
        check(saveProgress >= 0, "必须存在 saveProgress");
        String saveProgressBody = session.substring(saveProgress, Math.min(session.length(), saveProgress + 900));
        check(saveProgressBody.contains("KEY_ACTIVE"), "saveProgress 必须先确认会话仍处于激活状态");
        check(saveProgressBody.contains("KEY_COUNT"), "saveProgress 必须核对存档题目数量");
        check(session.contains("public static void savePosition("), "必须保留 savePosition 轻量定位保存");

        String update = read("src/com/zhongnei/lanben/UpdateManager.java");
        check(update.contains("KEY_REMOTE_CODE"), "必须记录上次查到的远端版本号");
        check(update.contains("putInt(KEY_REMOTE_CODE, "), "保存检查结果时必须写入远端版本号");
        check(update.contains("statusFor(BuildConfig.VERSION_CODE, prefs(context).getInt(KEY_REMOTE_CODE, 0))"),
                "首页状态行必须按当前版本实时重算，升级后不能再显示“发现新版本”");

        System.out.println("Persistence audit tests passed (" + assertions + " assertions).");
    }

    private static String read(String path) throws Exception {
        List<String> lines = Files.readAllLines(Paths.get(path), StandardCharsets.UTF_8);
        StringBuilder builder = new StringBuilder();
        for (String line : lines) {
            builder.append(line).append('\n');
        }
        return builder.toString();
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
