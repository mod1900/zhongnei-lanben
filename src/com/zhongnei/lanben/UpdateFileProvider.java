package com.zhongnei.lanben;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * 纯原生 ContentProvider，用于向系统安装器分享下载好的 APK。
 * 不依赖 AndroidX，仅开放应用缓存目录下 apk_update/ 内的文件，防止路径穿越。
 */
public class UpdateFileProvider extends ContentProvider {

    public static final String AUTHORITY = "com.zhongnei.lanben.fileprovider";
    public static final String APK_NAME = "update.apk";

    public static Uri uriForApk() {
        return Uri.parse("content://" + AUTHORITY + "/" + APK_NAME);
    }

    /** 下载目录：优先外部缓存（无需存储权限），退回内部缓存 */
    public static File apkDir(android.content.Context ctx) {
        File base = ctx.getExternalCacheDir();
        if (base == null) base = ctx.getCacheDir();
        return new File(base, "apk_update");
    }

    private File resolve(Uri uri) {
        if (getContext() == null) return null;
        String name = uri.getLastPathSegment();
        if (name == null || name.contains("..") || name.contains("/") || name.contains("\\")) return null;
        return new File(apkDir(getContext()), name);
    }

    @Override public boolean onCreate() { return true; }

    @Override public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection,
                                  String[] selectionArgs, String sortOrder) {
        File f = resolve(uri);
        if (f == null || !f.exists()) return null;
        String[] cols = (projection != null) ? projection
                : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor cursor = new MatrixCursor(cols, 1);
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) row[i] = f.getName();
            else if (OpenableColumns.SIZE.equals(cols[i])) row[i] = f.length();
        }
        cursor.addRow(row);
        return cursor;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File f = resolve(uri);
        if (f == null || !f.exists()) throw new FileNotFoundException(String.valueOf(uri));
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
