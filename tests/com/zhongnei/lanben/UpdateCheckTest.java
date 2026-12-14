package com.zhongnei.lanben;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * 更新检测的纯 Java 回归测试：只有远端版本号严格更高才提示新版本。
 * 防止再次把当前版本写死，导致已是最新版本仍弹出“发现新版本”。
 */
public final class UpdateCheckTest {

    private static int assertions;

    public static void main(String[] args) throws Exception {
        check(VersionCheck.statusFor(34, 34) == VersionCheck.LATEST, "相同版本号应判定为已是最新");
        check(VersionCheck.statusFor(34, 33) == VersionCheck.LATEST, "远端版本更低时不能提示更新");
        check(VersionCheck.statusFor(34, 35) == VersionCheck.NEW_VERSION, "远端版本更高才提示新版本");
        check(VersionCheck.statusFor(100, 101) == VersionCheck.NEW_VERSION, "高位版本号比较");
        check(VersionCheck.statusFor(BuildConfig.VERSION_CODE, BuildConfig.VERSION_CODE) == VersionCheck.LATEST,
                "以当前 BuildConfig 为基准时，同版本必须为最新");
        check(UpdateManager.STATUS_LATEST == VersionCheck.LATEST && UpdateManager.STATUS_NEW == VersionCheck.NEW_VERSION,
                "更新状态常量必须保持一致");

        List<String> lines = Files.readAllLines(Paths.get("src/com/zhongnei/lanben/UpdateManager.java"), StandardCharsets.UTF_8);
        StringBuilder source = new StringBuilder();
        for (String line : lines) {
            source.append(line).append('\n');
            if (line.contains("1.1.31") || line.matches(".*\\b33\\b.*")) {
                throw new AssertionError("更新逻辑中残留写死的旧版本号: " + line.trim());
            }
        }
        check(source.indexOf("fetchBest(BuildConfig.VERSION_CODE)") >= 0, "拉取更新必须传入当前版本号");
        check(source.indexOf("statusFor(BuildConfig.VERSION_CODE, updateInfoFetchBest.versionCode)") >= 0,
                "版本比较必须以当前版本号为基准");
        check(source.indexOf("\"当前版本 v\"") >= 0 && source.indexOf("append(BuildConfig.VERSION_NAME)") >= 0,
                "当前版本文案必须读取 BuildConfig");
        check(source.indexOf("v\" + BuildConfig.VERSION_NAME + \" 可正常使用") >= 0, "联网失败文案必须读取 BuildConfig");
        check(source.indexOf("当前已是最新版本") >= 0, "已是最新版本的提示必须存在");

        System.out.println("Update check tests passed (" + assertions + " assertions).");
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
