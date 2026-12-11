#!/bin/bash
# 中内蓝本 —— 纯本地 SDK 工具链构建脚本
# 流程：版本号更新 -> 资源编译(aapt2) -> 链接 -> Java编译(javac) -> dex(d8) -> 打包 -> 对齐(zipalign) -> 签名(apksigner)
set -euo pipefail

PROJ="/workspace/中内蓝本"
SDK="/opt/android-sdk"
BT="$SDK/build-tools/34.0.0"
PLATFORM="$SDK/platforms/android-34"
JAVA_HOME_DIR="$(dirname $(dirname $(readlink -f $(which java))))"

export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"
export JAVA_HOME="$JAVA_HOME_DIR"

echo "===== [1/8] 更新版本号（每次构建自动递增）====="
VC=$(grep '^VERSION_CODE=' "$PROJ/version.properties" | cut -d= -f2)
VN=$(grep '^VERSION_NAME=' "$PROJ/version.properties" | cut -d= -f2)
# versionCode 每次 +1；versionName 的补丁号每次 +1
NEW_VC=$((VC + 1))
IFS='.' read -r MAJOR MINOR PATCH <<< "$VN"
NEW_PATCH=$((PATCH + 1))
NEW_VN="${MAJOR}.${MINOR}.${NEW_PATCH}"
# 回写配置，保证下次构建继续递增
sed -i "s/^VERSION_CODE=.*/VERSION_CODE=$NEW_VC/" "$PROJ/version.properties"
sed -i "s/^VERSION_NAME=.*/VERSION_NAME=$NEW_VN/" "$PROJ/version.properties"
VC=$NEW_VC
VN=$NEW_VN
echo "本次版本: versionCode=$VC versionName=$VN"

# 同步 manifest 与 BuildConfig
sed -i "s/android:versionCode=\"[0-9]*\"/android:versionCode=\"$VC\"/" "$PROJ/AndroidManifest.xml"
sed -i "s/android:versionName=\"[^\"]*\"/android:versionName=\"$VN\"/" "$PROJ/AndroidManifest.xml"
sed -i "s/VERSION_NAME = \"[^\"]*\"/VERSION_NAME = \"$VN\"/" "$PROJ/src/com/zhongnei/lanben/BuildConfig.java"
sed -i "s/VERSION_CODE = [0-9]*/VERSION_CODE = $VC/" "$PROJ/src/com/zhongnei/lanben/BuildConfig.java"

# 若图标缺失则自动生成（仓库不存二进制图标，保证可复现构建；需 Pillow + numpy）
if [ ! -f "$PROJ/res/mipmap-xxxhdpi/ic_launcher.png" ]; then
  echo "生成应用图标..."
  python3 "$PROJ/tools/make_icon.py" 2>/dev/null || python3.11 "$PROJ/tools/make_icon.py" || echo "提示：图标自动生成需要 Pillow 与 numpy"
fi

echo "===== [2/8] 编译资源 (aapt2 compile) ====="
# 清理所有可重建目录，避免旧 class / DEX 残留导致“编译失败仍出包”。
rm -rf "$PROJ/build/res" "$PROJ/build/classes" "$PROJ/build/dex" "$PROJ/gen"
rm -f "$PROJ/build/base.apk" "$PROJ/build/unsigned.apk" "$PROJ/build/aligned.apk"
mkdir -p "$PROJ/build/res" "$PROJ/build/classes" "$PROJ/build/dex" "$PROJ/gen"
RES_ZIP="$PROJ/build/res/compiled.zip"
"$BT/aapt2" compile --dir "$PROJ/res" -o "$RES_ZIP"

echo "===== [3/8] 链接资源 + 生成 R.java (aapt2 link) ====="
"$BT/aapt2" link \
  -o "$PROJ/build/base.apk" \
  -I "$PLATFORM/android.jar" \
  --manifest "$PROJ/AndroidManifest.xml" \
  -R "$RES_ZIP" \
  --java "$PROJ/gen" \
  --min-sdk-version 21 \
  --target-sdk-version 34 \
  --version-code "$VC" \
  --version-name "$VN" \
  --auto-add-overlay

echo "===== [4/8] 编译 Java (javac) ====="
find "$PROJ/src" "$PROJ/gen" -name "*.java" > "$PROJ/build/sources.txt"
"$JAVA_HOME_DIR/bin/javac" -encoding UTF-8 -source 8 -target 8 \
  -classpath "$PLATFORM/android.jar" \
  -d "$PROJ/build/classes" \
  @"$PROJ/build/sources.txt"

echo "===== [5/8] 转换 DEX (d8) ====="
find "$PROJ/build/classes" -name "*.class" > "$PROJ/build/classes.txt"
"$BT/d8" --lib "$PLATFORM/android.jar" --min-api 21 \
  --output "$PROJ/build/dex" @"$PROJ/build/classes.txt"

echo "===== [6/8] 打入 DEX 并打包 ====="
cp "$PROJ/build/base.apk" "$PROJ/build/unsigned.apk"
cd "$PROJ/build/dex" && zip -q "$PROJ/build/unsigned.apk" classes.dex && cd "$PROJ"

echo "===== [7/8] 对齐 (zipalign) ====="
"$BT/zipalign" -p -f 4 "$PROJ/build/unsigned.apk" "$PROJ/build/aligned.apk"

echo "===== [8/8] 签名 (apksigner) ====="
"$BT/apksigner" sign \
  --ks "$PROJ/zhongnei.jks" \
  --ks-pass pass:123456 \
  --key-pass pass:123456 \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --out "$PROJ/build/中内蓝本-v${VN}-signed.apk" \
  "$PROJ/build/aligned.apk"

echo "===== 验证签名 ====="
"$BT/apksigner" verify --print-certs "$PROJ/build/中内蓝本-v${VN}-signed.apk" | head -8

echo "===== 构建完成 ====="
ls -lh "$PROJ/build/"*.apk
