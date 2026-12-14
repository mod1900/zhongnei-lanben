package com.zhongnei.lanben;

/**
 * 更新判定：纯 Java，无 Android 依赖，便于单元测试。
 * 当前版本始终以 BuildConfig.VERSION_CODE 为准，不得写死版本号。
 */
public final class VersionCheck {
    /** 已是最新版本 */
    public static final int LATEST = 1;
    /** 发现新版本 */
    public static final int NEW_VERSION = 2;

    private VersionCheck() {
    }

    /** 只有远端版本号严格更高才提示更新；相同或更低都视为当前已是最新。 */
    public static int statusFor(int localVersionCode, int remoteVersionCode) {
        return remoteVersionCode > localVersionCode ? NEW_VERSION : LATEST;
    }
}
