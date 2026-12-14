package com.zhongnei.lanben;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;

public class UpdateFileProvider extends ContentProvider {
    public static final String APK_NAME = "update.apk";
    public static final String AUTHORITY = "com.zhongnei.lanben.fileprovider";

    public static Uri uriForApk() {
        return Uri.parse("content://com.zhongnei.lanben.fileprovider/update.apk");
    }

    public static File apkDir(Context context) {
        File externalCacheDir = context.getExternalCacheDir();
        if (externalCacheDir == null) {
            externalCacheDir = context.getCacheDir();
        }
        return new File(externalCacheDir, "apk_update");
    }

    private File resolve(Uri uri) {
        String lastPathSegment;
        if (getContext() == null || (lastPathSegment = uri.getLastPathSegment()) == null || lastPathSegment.contains("..") || lastPathSegment.contains("/") || lastPathSegment.contains("\\")) {
            return null;
        }
        return new File(apkDir(getContext()), lastPathSegment);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override
    public Cursor query(Uri uri, String[] strArr, String str, String[] strArr2, String str2) {
        File fileResolve = resolve(uri);
        if (fileResolve == null || !fileResolve.exists()) {
            return null;
        }
        if (strArr == null) {
            strArr = new String[]{"_display_name", "_size"};
        }
        MatrixCursor matrixCursor = new MatrixCursor(strArr, 1);
        Object[] objArr = new Object[strArr.length];
        for (int i = 0; i < strArr.length; i++) {
            if ("_display_name".equals(strArr[i])) {
                objArr[i] = fileResolve.getName();
            } else if ("_size".equals(strArr[i])) {
                objArr[i] = Long.valueOf(fileResolve.length());
            }
        }
        matrixCursor.addRow(objArr);
        return matrixCursor;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String str) throws FileNotFoundException {
        File fileResolve = resolve(uri);
        if (fileResolve == null || !fileResolve.exists()) {
            throw new FileNotFoundException(String.valueOf(uri));
        }
        return ParcelFileDescriptor.open(fileResolve, 268435456);
    }

    @Override
    public Uri insert(Uri uri, ContentValues contentValues) {
        return null;
    }

    @Override
    public int delete(Uri uri, String str, String[] strArr) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues contentValues, String str, String[] strArr) {
        return 0;
    }
}
