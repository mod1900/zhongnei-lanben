package com.zhongnei.lanben;

import java.util.ArrayList;
import java.util.List;

/** 远程更新信息模型（对应 update.json，兼容多下载源与 sha256 校验） */
public class UpdateInfo {
    public int versionCode;
    public String versionName;
    public String apkUrl;                                // 主下载地址
    public final List<String> apkUrls = new ArrayList<>(); // 下载源列表（主源 + 备用，逐个尝试）
    public String sha256;                                // 可选：APK 的 SHA-256，用于下载后校验
    public long sizeBytes = -1;                          // 可选：APK 大小，用于完整性校验
    public String notes;                                 // 更新说明
    public boolean forceUpdate;
}
