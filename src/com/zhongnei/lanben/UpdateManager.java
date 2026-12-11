package com.zhongnei.lanben;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * 应用内更新：多源拉取 update.json -> 版本比对 -> 弹窗 -> 多源下载 APK（带进度）
 * -> SHA-256 / 大小校验 -> 调起系统安装。
 *
 * 设计要点：
 * 1. 更新清单内置多个可访问源，逐个尝试，任一成功即可；
 * 2. 检查失败时「友好降级」——不打扰用户刷题，仅手动检查时给一句温和提示；
 * 3. 断网 / 更新源未部署时，应用完全正常可用，不会出现吓人的"检查失败"报错。
 */
public class UpdateManager {

    /**
     * 更新清单地址列表，按顺序尝试。
     * 优先 jsDelivr CDN（国内可访问性好），其次 GitHub raw、ghproxy 代理。
     * 如需接入自建更新服务，把地址加到数组最前面即可。
     */
    private static final String[] UPDATE_JSON_URLS = {
            "https://cdn.jsdelivr.net/gh/mod1900/zhongnei-lanben@main/update.json",
            "https://fastly.jsdelivr.net/gh/mod1900/zhongnei-lanben@main/update.json",
            "https://raw.githubusercontent.com/mod1900/zhongnei-lanben/main/update.json",
            "https://ghproxy.net/https://raw.githubusercontent.com/mod1900/zhongnei-lanben/main/update.json"
    };

    private static final int TIMEOUT = 12000;

    /** Activity 是否仍可安全更新 UI（销毁/ finishing 后不再回调，避免崩溃与窗口泄漏） */
    private static boolean alive(Activity a) {
        return a != null && !a.isFinishing()
                && (Build.VERSION.SDK_INT < 17 || !a.isDestroyed());
    }

    /**
     * 检查更新；manual=true 表示用户主动点击（会给结果提示），false 表示启动静默检查。
     *
     * 关键设计：CDN（jsDelivr 等）按分支缓存 @main 引用，缓存期可达 12 小时～7 天，
     * 且实测**忽略查询串**——即使追加时间戳参数仍可能返回旧版清单，
     * 因此不能依赖「时间戳穿透」，也不能「第一个成功即采用」。本实现：
     * 1. 并发请求全部源（互不阻塞，最慢的源不拖累整体）；
     * 2. 取 versionCode 最大的那份清单，避免旧缓存导致误判「已是最新」。
     */
    public static void checkUpdate(final Activity activity, final boolean manual) {
        new Thread(new Runnable() {
            @Override public void run() {
                final int n = UPDATE_JSON_URLS.length;
                final UpdateInfo[] results = new UpdateInfo[n];
                Thread[] workers = new Thread[n];

                for (int i = 0; i < n; i++) {
                    final int slot = i;
                    final String base = UPDATE_JSON_URLS[i];
                    workers[i] = new Thread(new Runnable() {
                        @Override public void run() {
                            results[slot] = fetchManifest(base);
                        }
                    });
                    workers[i].start();
                }
                // 等待全部源返回（每个源自身有超时，不会无限等待）
                for (Thread t : workers) {
                    try { t.join(); } catch (InterruptedException ignored) { }
                }

                UpdateInfo best = null;
                for (UpdateInfo info : results) {
                    if (info == null) continue;
                    if (best == null || info.versionCode > best.versionCode) best = info;
                }

                // 所有源都拿不到清单：友好降级，不阻断使用
                if (best == null) {
                    if (manual) toast(activity,
                            "暂时无法连接更新服务器，当前 v" + BuildConfig.VERSION_NAME + " 可正常使用");
                    return;
                }

                final UpdateInfo info = best;
                if (info.versionCode > BuildConfig.VERSION_CODE) {
                    activity.runOnUiThread(new Runnable() {
                        @Override public void run() {
                            if (alive(activity)) showUpdateDialog(activity, info);
                        }
                    });
                } else if (manual) {
                    final String remote = info.versionName.isEmpty() ? "" : info.versionName;
                    toast(activity, "当前已是最新版本 v" + BuildConfig.VERSION_NAME
                            + (remote.isEmpty() || remote.equals(BuildConfig.VERSION_NAME)
                                ? "" : "（服务器 v" + remote + "）"));
                }
            }
        }).start();
    }

    /** 拉取单个清单源并解析；任何失败都返回 null（由调用方汇总） */
    private static UpdateInfo fetchManifest(String base) {
        HttpURLConnection conn = null;
        try {
            String url = base + (base.contains("?") ? "&" : "?")
                    + "_t=" + System.currentTimeMillis();
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(TIMEOUT);
            conn.setReadTimeout(TIMEOUT);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Cache-Control", "no-cache, no-store");
            conn.setRequestProperty("Pragma", "no-cache");
            conn.setUseCaches(false);
            if (conn.getResponseCode() != 200) return null;
            InputStream in = conn.getInputStream();
            String text = readAll(in);
            in.close();
            if (text == null || !text.trim().startsWith("{")) return null;
            return parse(text);
        } catch (Exception e) {
            return null;   // 当前源不可用
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** 解析清单 JSON；字段缺失或非法时返回 null */
    private static UpdateInfo parse(String json) {
        try {
            JSONObject obj = new JSONObject(json);
            UpdateInfo info = new UpdateInfo();
            info.versionCode = obj.getInt("versionCode");
            info.versionName = obj.optString("versionName", "");
            info.apkUrl = obj.optString("apkUrl", "");
            info.notes = obj.optString("notes", obj.optString("changelog", "优化与修复"));
            info.forceUpdate = obj.optBoolean("forceUpdate", false);
            info.sha256 = obj.optString("sha256", null);
            info.sizeBytes = obj.optLong("sizeBytes", -1);

            // 汇总下载源：apkUrls 数组 + 主 apkUrl（去重，主源优先）
            JSONArray arr = obj.optJSONArray("apkUrls");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    String u = arr.optString(i, "");
                    if (!u.isEmpty() && !info.apkUrls.contains(u)) info.apkUrls.add(u);
                }
            }
            if (!info.apkUrl.isEmpty() && !info.apkUrls.contains(info.apkUrl)) {
                info.apkUrls.add(0, info.apkUrl);
            }
            // 为 GitHub release 链接自动补充 CDN 加速源（国内可访问性更好）
            addMirrorSources(info);
            return info;
        } catch (Exception e) {
            return null;
        }
    }

    /** 把 github.com/release 下载链接转换为 jsDelivr / ghproxy 镜像，加到下载源列表 */
    private static void addMirrorSources(UpdateInfo info) {
        List<String> mirrors = new ArrayList<>();
        for (String u : new ArrayList<>(info.apkUrls)) {
            // https://github.com/OWNER/REPO/releases/download/TAG/FILE
            String gh = "https://github.com/";
            if (u.startsWith(gh) && u.contains("/releases/download/")) {
                String path = u.substring(gh.length());
                // jsDelivr 不支持 release 附件，用 ghproxy 代理
                mirrors.add("https://ghproxy.net/" + u);
                mirrors.add("https://gh-proxy.com/" + u);
            }
            // raw.githubusercontent.com -> jsDelivr
            String raw = "https://raw.githubusercontent.com/";
            if (u.startsWith(raw)) {
                String rest = u.substring(raw.length());
                int slash = rest.indexOf('/');
                if (slash > 0) {
                    String owner = rest.substring(0, slash);
                    String remain = rest.substring(slash + 1);
                    int second = remain.indexOf('/');
                    if (second > 0) {
                        String repo = remain.substring(0, second);
                        String file = remain.substring(second + 1);
                        mirrors.add("https://cdn.jsdelivr.net/gh/" + owner + "/" + repo + "@main/" + file);
                    }
                }
            }
        }
        for (String m : mirrors) if (!info.apkUrls.contains(m)) info.apkUrls.add(m);
    }

    private static void showUpdateDialog(final Activity activity, final UpdateInfo info) {
        Sheet.confirm(activity, "发现新版本 v" + info.versionName, info.notes,
                "立即更新", info.forceUpdate ? "退出应用" : "暂不更新", new Runnable() {
                    @Override public void run() { downloadAndInstall(activity, info); }
                });
    }

    @SuppressWarnings("deprecation")
    private static void downloadAndInstall(final Activity activity, final UpdateInfo info) {
        final ProgressDialog pd = new ProgressDialog(activity);
        pd.setTitle("正在下载 v" + info.versionName);
        pd.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        pd.setMax(100);
        pd.setCancelable(false);
        pd.show();

        new Thread(new Runnable() {
            @Override public void run() {
                for (String url : info.apkUrls) {
                    try {
                        downloadOne(activity, info, url, pd);
                        activity.runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (!alive(activity)) return;
                                pd.dismiss();
                                installApk(activity);
                            }
                        });
                        return;
                    } catch (Exception ignored) {
                        // 当前源失败，尝试下一个
                    }
                }
                activity.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (!alive(activity)) return;
                        pd.dismiss();
                        Toast.makeText(activity, "下载失败，请稍后重试", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }).start();
    }

    /** 从单个源下载 APK 并做完整性校验 */
    @SuppressWarnings("deprecation")
    private static void downloadOne(final Activity activity, UpdateInfo info, String url,
                                    final ProgressDialog pd) throws Exception {
        HttpURLConnection conn = null;
        File dir = UpdateFileProvider.apkDir(activity);
        if (!dir.exists()) dir.mkdirs();
        File apk = new File(dir, UpdateFileProvider.APK_NAME);
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(TIMEOUT);
            conn.setReadTimeout(TIMEOUT);
            conn.setInstanceFollowRedirects(true);
            if (conn.getResponseCode() != 200) throw new Exception("HTTP " + conn.getResponseCode());

            final int total = conn.getContentLength();
            InputStream in = conn.getInputStream();
            FileOutputStream out = new FileOutputStream(apk);
            byte[] buf = new byte[8192];
            int n;
            long downloaded = 0;
            int lastProgress = -1;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                downloaded += n;
                if (total > 0) {
                    final int progress = (int) (downloaded * 100L / total);
                    if (progress != lastProgress) {
                        lastProgress = progress;
                        activity.runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (alive(activity)) pd.setProgress(progress);
                            }
                        });
                    }
                }
            }
            out.flush();
            out.close();
            in.close();

            if (total > 0 && downloaded != total) throw new Exception("下载不完整");
            if (info.sizeBytes > 0 && apk.length() != info.sizeBytes) throw new Exception("大小校验失败");
            if (info.sha256 != null && !info.sha256.isEmpty()) {
                String actual = sha256Of(apk);
                if (!actual.equalsIgnoreCase(info.sha256)) throw new Exception("SHA-256 校验失败");
            }
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    @SuppressWarnings("deprecation")
    private static void installApk(Activity activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!activity.getPackageManager().canRequestPackageInstalls()) {
                Toast.makeText(activity, "请允许安装未知应用后再次点击更新", Toast.LENGTH_LONG).show();
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(i);
                return;
            }
        }
        Uri uri = UpdateFileProvider.uriForApk();
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            activity.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(activity, "无法调起安装器", Toast.LENGTH_SHORT).show();
        }
    }

    private static String sha256Of(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        FileInputStream in = new FileInputStream(f);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) md.update(buf, 0, n);
        in.close();
        byte[] d = md.digest();
        StringBuilder sb = new StringBuilder();
        for (byte b : d) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) != -1) bos.write(buf, 0, n);
        return new String(bos.toByteArray(), "UTF-8");
    }

    private static void toast(final Activity activity, final String msg) {
        if (!alive(activity)) return;
        activity.runOnUiThread(new Runnable() {
            @Override public void run() {
                if (alive(activity)) Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
