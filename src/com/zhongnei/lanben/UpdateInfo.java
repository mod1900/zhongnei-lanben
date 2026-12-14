package com.zhongnei.lanben;

import java.util.ArrayList;
import java.util.List;

public class UpdateInfo {
    public String apkUrl;
    public boolean forceUpdate;
    public String notes;
    public String sha256;
    public int versionCode;
    public String versionName;
    public final List<String> apkUrls = new ArrayList();
    public long sizeBytes = -1;
}
