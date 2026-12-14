package com.zhongnei.lanben;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import com.zhongnei.lanben.Sheet;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReferenceArray;
import org.json.JSONArray;
import org.json.JSONObject;

public final class UpdateManager {
    private static final char[] HEX = "0123456789abcdef".toCharArray();
    private static final long AUTO_MIN_INTERVAL_MS = 21600000;
    private static final long AUTO_RETRY_INTERVAL_MS = 1800000;
    private static final int CONNECT_TIMEOUT = 6000;
    private static final String KEY_AUTO = "auto_enabled";
    private static final String KEY_IGNORED_CODE = "ignored_version_code";
    private static final String KEY_LAST_CHECK = "last_check";
    private static final String KEY_LAST_STATUS = "last_status";
    private static final String KEY_REMOTE_NAME = "remote_name";
    private static final String KEY_REMOTE_CODE = "remote_code";
    private static final long OVERALL_TIMEOUT_MS = 10000;
    private static final String PREF_UPDATE = "zhongnei_lanben_update";
    private static final int READ_TIMEOUT = 8000;
    private static final long SILENT_DELAY_MS = 1500;
    public static final int STATUS_FAILED = 3;
    public static final int STATUS_LATEST = 1;
    public static final int STATUS_NEW = 2;
    public static final int STATUS_UNKNOWN = 0;
    private static final String[] UPDATE_JSON_URLS = {"https://cdn.jsdelivr.net/gh/mod1900/zhongnei-lanben@main/update.json", "https://fastly.jsdelivr.net/gh/mod1900/zhongnei-lanben@main/update.json", "https://gcore.jsdelivr.net/gh/mod1900/zhongnei-lanben@main/update.json", "https://raw.githubusercontent.com/mod1900/zhongnei-lanben/main/update.json", "https://api.github.com/repos/mod1900/zhongnei-lanben/contents/update.json?ref=main", "https://gh-proxy.com/https://raw.githubusercontent.com/mod1900/zhongnei-lanben/main/update.json", "https://ghfast.top/https://raw.githubusercontent.com/mod1900/zhongnei-lanben/main/update.json"};
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final AtomicBoolean CHECKING = new AtomicBoolean(false);
    private static final AtomicBoolean AUTO_SCHEDULED = new AtomicBoolean(false);
    private static final AtomicBoolean DOWNLOADING = new AtomicBoolean(false);
    private static final List<OnResult> PENDING = new ArrayList();

    public interface OnResult {
        void onResult(int i, UpdateInfo updateInfo);
    }

    private UpdateManager() {
    }

    public static void checkManual(final Activity activity, final Runnable runnable) {
        if (alive(activity)) {
            final Dialog dialogLoading = Sheet.loading(activity, "检查更新", "正在连接更新服务器…");
            startCheck(activity, new OnResult() {
                @Override
                public void onResult(int i, UpdateInfo updateInfo) {
                    UpdateManager.safeDismiss(dialogLoading);
                    if (UpdateManager.alive(activity)) {
                        UpdateManager.showManualResult(activity, i, updateInfo);
                        Runnable runnable2 = runnable;
                        if (runnable2 != null) {
                            runnable2.run();
                        }
                    }
                }
            });
        }
    }

    public static void checkManual(Activity activity) {
        checkManual(activity, null);
    }

    public static void checkAuto(final Activity activity, final Runnable runnable) {
        if (alive(activity) && isAutoEnabled(activity) && shouldCheckAuto(activity) && AUTO_SCHEDULED.compareAndSet(false, true)) {
            MAIN.postDelayed(new Runnable() {
                @Override
                public void run() {
                    UpdateManager.AUTO_SCHEDULED.set(false);
                    if (UpdateManager.alive(activity) && UpdateManager.isAutoEnabled(activity) && UpdateManager.shouldCheckAuto(activity) && !UpdateManager.CHECKING.get()) {
                        UpdateManager.startCheck(activity, new OnResult() {
                            @Override
                            public void onResult(int i, UpdateInfo updateInfo) {
                                if (i == 2 && UpdateManager.alive(activity) && updateInfo.versionCode != UpdateManager.ignoredVersionCode(activity)) {
                                    UpdateManager.showUpdateDialog(activity, updateInfo);
                                }
                                if (runnable != null) {
                                    runnable.run();
                                }
                            }
                        });
                    }
                }
            }, SILENT_DELAY_MS);
        }
    }

    public static void checkAuto(Activity activity) {
        checkAuto(activity, null);
    }

    public static boolean isAutoEnabled(Context context) {
        return prefs(context).getBoolean(KEY_AUTO, true);
    }

    public static void setAutoEnabled(Context context, boolean z) {
        prefs(context).edit().putBoolean(KEY_AUTO, z).apply();
    }

    public static long lastCheckTime(Context context) {
        return prefs(context).getLong(KEY_LAST_CHECK, 0L);
    }

    public static int lastStatus(Context context) {
        return prefs(context).getInt(KEY_LAST_STATUS, 0);
    }

    public static String lastRemoteName(Context context) {
        return prefs(context).getString(KEY_REMOTE_NAME, "");
    }

    public static int ignoredVersionCode(Context context) {
        return prefs(context).getInt(KEY_IGNORED_CODE, -1);
    }

    public static void setIgnoredVersionCode(Context context, int i) {
        prefs(context).edit().putInt(KEY_IGNORED_CODE, i).apply();
    }

    /** 以本地版本号为准：只有远端版本号严格更高才视为有新版本。 */
    public static int statusFor(int localVersionCode, int remoteVersionCode) {
        return VersionCheck.statusFor(localVersionCode, remoteVersionCode);
    }

    public static String statusLine(Context context) {
        long jLastCheckTime = lastCheckTime(context);
        if (jLastCheckTime <= 0) {
            return isAutoEnabled(context) ? "自动检查更新：已开启" : "自动检查更新：已关闭";
        }
        String strRelativeTime = relativeTime(jLastCheckTime);
        // 状态按“本地版本号 vs 上次查到的远端版本号”实时重算：
        // 升级后即使还没重新检查，也不会继续显示“发现新版本”。
        int iStatus = lastStatus(context);
        if (iStatus == STATUS_NEW) {
            iStatus = statusFor(BuildConfig.VERSION_CODE, prefs(context).getInt(KEY_REMOTE_CODE, 0));
        }
        switch (iStatus) {
            case 1:
                return "上次检查 " + strRelativeTime + " · 当前已是最新版本 v" + BuildConfig.VERSION_NAME;
            case 2:
                String strLastRemoteName = lastRemoteName(context);
                return "上次检查 " + strRelativeTime + " · 发现新版本" + (strLastRemoteName.isEmpty() ? "" : " v" + strLastRemoteName);
            case 3:
                return "上次检查 " + strRelativeTime + " · 未能连接更新服务器";
            default:
                return "上次检查 " + strRelativeTime;
        }
    }

    public static void startCheck(final Activity activity, OnResult onResult) {
        List<OnResult> list = PENDING;
        synchronized (list) {
            AtomicBoolean atomicBoolean = CHECKING;
            if (atomicBoolean.get()) {
                list.add(onResult);
                return;
            }
            atomicBoolean.set(true);
            list.add(onResult);
            if (!isNetworkAvailable(activity)) {
                finishCheck(activity, 3, null);
            } else {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        int i;
                        UpdateInfo updateInfoFetchBest = UpdateManager.fetchBest(BuildConfig.VERSION_CODE);
                        if (updateInfoFetchBest == null) {
                            i = 3;
                        } else {
                            i = statusFor(BuildConfig.VERSION_CODE, updateInfoFetchBest.versionCode);
                        }
                        UpdateManager.finishCheck(activity, i, updateInfoFetchBest);
                    }
                }, "update-check").start();
            }
        }
    }

    public static void finishCheck(Activity activity, final int i, final UpdateInfo updateInfo) {
        final OnResult[] onResultArr;
        saveResult(activity, i, updateInfo);
        List<OnResult> list = PENDING;
        synchronized (list) {
            onResultArr = (OnResult[]) list.toArray(new OnResult[0]);
            list.clear();
            CHECKING.set(false);
        }
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                for (OnResult onResult : onResultArr) {
                    onResult.onResult(i, updateInfo);
                }
            }
        });
    }

    public static UpdateInfo fetchBest(final int i) {
        int length = UPDATE_JSON_URLS.length;
        final AtomicReferenceArray atomicReferenceArray = new AtomicReferenceArray(length);
        final CountDownLatch countDownLatch = new CountDownLatch(length);
        final AtomicBoolean atomicBoolean = new AtomicBoolean(false);
        for (int i2 = 0; i2 < length; i2++) {
            final String str = UPDATE_JSON_URLS[i2];
            final int i3 = i2;
            Thread thread = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        UpdateInfo updateInfoFetchManifest = UpdateManager.fetchManifest(str);
                        if (updateInfoFetchManifest != null) {
                            atomicReferenceArray.set(i3, updateInfoFetchManifest);
                            if (updateInfoFetchManifest.versionCode > i) {
                                atomicBoolean.set(true);
                            }
                        }
                    } catch (Throwable th) {
                    }
                    countDownLatch.countDown();
                }
            }, "update-src-" + i2);
            thread.setDaemon(true);
            thread.start();
        }
        long jCurrentTimeMillis = System.currentTimeMillis() + OVERALL_TIMEOUT_MS;
        while (!atomicBoolean.get()) {
            long jCurrentTimeMillis2 = jCurrentTimeMillis - System.currentTimeMillis();
            if (jCurrentTimeMillis2 <= 0) {
                break;
            }
            try {
                if (countDownLatch.await(Math.min(jCurrentTimeMillis2, 200L), TimeUnit.MILLISECONDS)) {
                    break;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        UpdateInfo updateInfo = null;
        for (int i4 = 0; i4 < length; i4++) {
            UpdateInfo updateInfo2 = (UpdateInfo) atomicReferenceArray.get(i4);
            if (updateInfo2 != null && (updateInfo == null || updateInfo2.versionCode > updateInfo.versionCode)) {
                updateInfo = updateInfo2;
            }
        }
        return updateInfo;
    }

    public static UpdateInfo fetchManifest(String url) {
        HttpURLConnection connection = null;
        try {
            String separator = url.contains("?") ? "&" : "?";
            connection = (HttpURLConnection) new URL(url + separator + "_t=" + System.currentTimeMillis())
                    .openConnection();
            connection.setConnectTimeout(CONNECT_TIMEOUT);
            connection.setReadTimeout(READ_TIMEOUT);
            connection.setRequestMethod("GET");
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("Accept",
                    url.contains("api.github.com") ? "application/vnd.github.raw" : "application/json");
            connection.setRequestProperty("Cache-Control", "no-cache, no-store");
            connection.setRequestProperty("Pragma", "no-cache");
            connection.setUseCaches(false);
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null;
            }
            String all;
            try (InputStream input = connection.getInputStream()) {
                all = readAll(input);
            }
            String json = all.trim();
            return json.startsWith("{") ? parse(json) : null;
        } catch (Exception error) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static UpdateInfo parse(String str) {
        try {
            JSONObject jSONObject = new JSONObject(str);
            UpdateInfo updateInfo = new UpdateInfo();
            updateInfo.versionCode = jSONObject.getInt("versionCode");
            updateInfo.versionName = jSONObject.optString("versionName", "");
            updateInfo.apkUrl = jSONObject.optString("apkUrl", "");
            updateInfo.notes = jSONObject.optString("notes", jSONObject.optString("changelog", "优化与修复"));
            updateInfo.forceUpdate = jSONObject.optBoolean("forceUpdate", false);
            updateInfo.sha256 = jSONObject.optString("sha256", null);
            updateInfo.sizeBytes = jSONObject.optLong("sizeBytes", -1L);
            JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("apkUrls");
            if (jSONArrayOptJSONArray != null) {
                for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                    String strOptString = jSONArrayOptJSONArray.optString(i, "");
                    if (!strOptString.isEmpty() && !updateInfo.apkUrls.contains(strOptString)) {
                        updateInfo.apkUrls.add(strOptString);
                    }
                }
            }
            if (!updateInfo.apkUrl.isEmpty() && !updateInfo.apkUrls.contains(updateInfo.apkUrl)) {
                updateInfo.apkUrls.add(0, updateInfo.apkUrl);
            }
            addMirrorSources(updateInfo);
            return updateInfo;
        } catch (Exception e) {
            return null;
        }
    }

    private static void addMirrorSources(UpdateInfo updateInfo) {
        ArrayList<String> arrayList = new ArrayList();
        Iterator it = new ArrayList(updateInfo.apkUrls).iterator();
        while (it.hasNext()) {
            String str = (String) it.next();
            if (str.startsWith("https://github.com/") && str.contains("/releases/download/")) {
                arrayList.add("https://gh-proxy.com/" + str);
                arrayList.add("https://ghfast.top/" + str);
            }
        }
        for (String str2 : arrayList) {
            if (!updateInfo.apkUrls.contains(str2)) {
                updateInfo.apkUrls.add(str2);
            }
        }
    }

    public static void showManualResult(Activity activity, int i, UpdateInfo updateInfo) {
        String str;
        switch (i) {
            case 1:
                String strLastRemoteName = updateInfo == null ? lastRemoteName(activity) : updateInfo.versionName;
                StringBuilder sbAppend = new StringBuilder().append("当前版本 v").append(BuildConfig.VERSION_NAME)
                        .append("（版本号 ").append(BuildConfig.VERSION_CODE).append("）\n");
                if (strLastRemoteName == null || strLastRemoteName.isEmpty() || strLastRemoteName.equals(BuildConfig.VERSION_NAME)) {
                    str = "服务器上也没有更新的版本，无需更新。";
                } else {
                    str = "服务器版本 v" + strLastRemoteName + "，无需更新。";
                }
                Sheet.info(activity, "当前已是最新版本", sbAppend.append(str).toString(), "知道了");
                break;
            case 2:
                showUpdateDialog(activity, updateInfo);
                break;
            default:
                Sheet.info(activity, "未能连接更新服务器", "已尝试多个更新源，但都没有成功。\n可能原因：当前无网络连接，或所处网络无法访问更新服务器。\n\n当前版本 v" + BuildConfig.VERSION_NAME + " 可正常使用，不影响刷题。", "知道了");
                break;
        }
    }

    public static void showUpdateDialog(final Activity activity, final UpdateInfo updateInfo) {
        if (!alive(activity) || updateInfo == null) {
            return;
        }
        final boolean z = updateInfo.forceUpdate;
        StringBuilder sb = new StringBuilder();
        sb.append("当前版本 v").append(BuildConfig.VERSION_NAME).append('\n');
        sb.append("最新版本 v").append(updateInfo.versionName).append('\n');
        if (updateInfo.sizeBytes > 0) {
            sb.append("安装包大小 ").append(formatSize(updateInfo.sizeBytes)).append('\n');
        }
        sb.append('\n').append((updateInfo.notes == null || updateInfo.notes.isEmpty()) ? "优化与修复" : updateInfo.notes);
        Sheet.confirm(activity, "发现新版本 v" + updateInfo.versionName, sb.toString(), "立即更新", z ? "退出应用" : "暂不更新", new Runnable() {
            @Override
            public void run() {
                UpdateManager.downloadAndInstall(activity, updateInfo);
            }
        }, new Runnable() {
            @Override
            public void run() {
                if (!z) {
                    UpdateManager.setIgnoredVersionCode(activity, updateInfo.versionCode);
                } else {
                    activity.finishAffinity();
                }
            }
        }, UI.PRIMARY, UI.PRIMARY_DARK, !z);
    }

    public static void downloadAndInstall(final Activity activity, final UpdateInfo updateInfo) {
        if (alive(activity)) {
            if (!DOWNLOADING.compareAndSet(false, true)) {
                Sheet.info(activity, "更新下载中", "已有一个下载任务正在进行，请等待当前任务完成。", "知道了");
            } else {
                final Sheet.Progress progress = Sheet.progress(activity, "正在下载 v" + updateInfo.versionName);
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Iterator<String> it = updateInfo.apkUrls.iterator();
                            while (it.hasNext()) {
                                try {
                                    UpdateManager.downloadOne(activity, updateInfo, it.next(), progress);
                                    UpdateManager.MAIN.post(new Runnable() {
                                        @Override
                                        public void run() {
                                            progress.dismiss();
                                            if (UpdateManager.alive(activity)) {
                                                UpdateManager.installApk(activity);
                                            }
                                        }
                                    });
                                    return;
                                } catch (Exception e) {
                                }
                            }
                            UpdateManager.MAIN.post(new Runnable() {
                                @Override
                                public void run() {
                                    progress.dismiss();
                                    if (UpdateManager.alive(activity)) {
                                        Sheet.info(activity, "下载失败", "已尝试 " + updateInfo.apkUrls.size() + " 个下载源，但都没有成功。\n请检查网络后重新检查更新。", "知道了");
                                    }
                                }
                            });
                        } finally {
                            UpdateManager.DOWNLOADING.set(false);
                        }
                    }
                }, "update-download").start();
            }
        }
    }

    public static void downloadOne(Activity activity, UpdateInfo updateInfo, String url,
                                   final Sheet.Progress progress) throws Exception {
        File apkDir = UpdateFileProvider.apkDir(activity);
        if (!apkDir.exists() && !apkDir.mkdirs() && !apkDir.isDirectory()) {
            throw new Exception("无法创建下载目录");
        }
        File target = new File(apkDir, UpdateFileProvider.APK_NAME);
        File temporary = new File(apkDir, "update.apk.download");
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(CONNECT_TIMEOUT);
            connection.setReadTimeout(READ_TIMEOUT);
            connection.setInstanceFollowRedirects(true);
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new Exception("HTTP " + connection.getResponseCode());
            }

            int contentLength = connection.getContentLength();
            long downloaded = 0L;
            int lastPercent = -1;
            try (InputStream input = connection.getInputStream();
                 FileOutputStream output = new FileOutputStream(temporary, false)) {
                byte[] buffer = new byte[32 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                    downloaded += count;
                    if (contentLength > 0) {
                        final int percent = (int) (downloaded * 100 / contentLength);
                        if (percent != lastPercent) {
                            lastPercent = percent;
                            MAIN.post(new Runnable() {
                                @Override
                                public void run() {
                                    progress.setProgress(percent);
                                }
                            });
                        }
                    }
                }
                output.flush();
            }

            if (contentLength > 0 && downloaded != contentLength) {
                throw new Exception("下载不完整");
            }
            if (updateInfo.sizeBytes > 0 && temporary.length() != updateInfo.sizeBytes) {
                throw new Exception("大小校验失败");
            }
            if (updateInfo.sha256 != null && !updateInfo.sha256.isEmpty()
                    && !sha256Of(temporary).equalsIgnoreCase(updateInfo.sha256)) {
                throw new Exception("SHA-256 校验失败");
            }
            if (target.exists() && !target.delete()) {
                throw new Exception("无法替换旧安装包");
            }
            if (!temporary.renameTo(target)) {
                throw new Exception("无法保存安装包");
            }
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
            if (temporary.exists()) {
                temporary.delete();
            }
        }
    }

    public static void installApk(Activity activity) {
        if (Build.VERSION.SDK_INT >= 26 && !activity.getPackageManager().canRequestPackageInstalls()) {
            Sheet.info(activity, "需要安装权限", "系统要求先允许「安装未知应用」，授权后请再次点击检查更新。", "去授权");
            try {
                activity.startActivity(new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", Uri.parse("package:" + activity.getPackageName())));
                return;
            } catch (Exception e) {
                return;
            }
        }
        Uri uriUriForApk = UpdateFileProvider.uriForApk();
        Intent intent = new Intent("android.intent.action.VIEW");
        intent.setDataAndType(uriUriForApk, "application/vnd.android.package-archive");
        intent.addFlags(1);
        intent.addFlags(268435456);
        try {
            activity.startActivity(intent);
        } catch (Exception e2) {
            Sheet.info(activity, "无法调起安装器", "请到系统文件管理器中手动安装已下载的安装包。", "知道了");
        }
    }

    public static boolean alive(Activity activity) {
        return (activity == null || activity.isFinishing() || activity.isDestroyed()) ? false : true;
    }

    public static void safeDismiss(Dialog dialog) {
        if (dialog == null) {
            return;
        }
        try {
            if (dialog.isShowing()) {
                dialog.dismiss();
            }
        } catch (Exception e) {
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF_UPDATE, 0);
    }

    public static boolean shouldCheckAuto(Context context) {
        long jLastCheckTime = lastCheckTime(context);
        if (jLastCheckTime <= 0) {
            return true;
        }
        return System.currentTimeMillis() - jLastCheckTime >= (lastStatus(context) == 3 ? AUTO_RETRY_INTERVAL_MS : AUTO_MIN_INTERVAL_MS);
    }

    private static void saveResult(Context context, int i, UpdateInfo updateInfo) {
        SharedPreferences.Editor editorEdit = prefs(context).edit();
        editorEdit.putLong(KEY_LAST_CHECK, System.currentTimeMillis());
        editorEdit.putInt(KEY_LAST_STATUS, i);
        editorEdit.putString(KEY_REMOTE_NAME, (updateInfo == null || updateInfo.versionName == null) ? "" : updateInfo.versionName);
        editorEdit.putInt(KEY_REMOTE_CODE, updateInfo == null ? 0 : updateInfo.versionCode);
        editorEdit.apply();
    }

    private static boolean isNetworkAvailable(Context context) {
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getApplicationContext().getSystemService("connectivity");
            if (connectivityManager == null) {
                return true;
            }
            NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            if (activeNetworkInfo != null) {
                if (activeNetworkInfo.isConnected()) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return true;
        }
    }

    private static String relativeTime(long j) {
        long jCurrentTimeMillis = System.currentTimeMillis() - j;
        if (jCurrentTimeMillis < 60000) {
            return "刚刚";
        }
        if (jCurrentTimeMillis < 3600000) {
            return (jCurrentTimeMillis / 60000) + " 分钟前";
        }
        if (jCurrentTimeMillis < 86400000) {
            return (jCurrentTimeMillis / 3600000) + " 小时前";
        }
        return (jCurrentTimeMillis / 86400000) + " 天前";
    }

    private static String formatSize(long j) {
        return j >= 1048576 ? String.format("%.1f MB", Float.valueOf((j / 1024.0f) / 1024.0f)) : String.format("%.0f KB", Float.valueOf(j / 1024.0f));
    }

    private static String sha256Of(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (FileInputStream input = new FileInputStream(file)) {
            byte[] buffer = new byte[32 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                digest.update(buffer, 0, count);
            }
        }
        byte[] hash = digest.digest();
        char[] result = new char[hash.length * 2];
        for (int i = 0; i < hash.length; i++) {
            int value = hash[i] & 0xff;
            result[i * 2] = HEX[value >>> 4];
            result[i * 2 + 1] = HEX[value & 0x0f];
        }
        return new String(result);
    }

    private static String readAll(InputStream inputStream) throws Exception {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = new byte[4096];
        while (true) {
            int i = inputStream.read(bArr);
            if (i == -1) {
                return new String(byteArrayOutputStream.toByteArray(), "UTF-8");
            }
            byteArrayOutputStream.write(bArr, 0, i);
        }
    }
}
