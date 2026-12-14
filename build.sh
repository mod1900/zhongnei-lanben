#!/usr/bin/env bash
# 中内蓝本：仅使用本地 Android SDK 工具链构建。
# 默认构建 version.properties 中的版本；仅 INCREMENT_VERSION=1 时递增补丁号。
set -euo pipefail

PROJ="${PROJECT_DIR:-$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)}"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/opt/android-sdk}}"
BT="${ANDROID_BUILD_TOOLS:-$SDK/build-tools/34.0.0}"
PLATFORM="${ANDROID_PLATFORM:-$SDK/platforms/android-34}"
JAVA_HOME_DIR="${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")}"

export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"
export JAVA_HOME="$JAVA_HOME_DIR"

for tool in aapt2 d8 zipalign apksigner; do
  if [ ! -x "$BT/$tool" ]; then
    echo "缺少 Android 构建工具：$BT/$tool" >&2
    exit 1
  fi
done
if [ ! -f "$PLATFORM/android.jar" ]; then
  echo "缺少 Android 平台：$PLATFORM/android.jar" >&2
  exit 1
fi
if [ ! -x "$JAVA_HOME_DIR/bin/javac" ] && [ -z "${ECJ_JAR:-}" ]; then
  echo "缺少 JDK javac：可安装 JDK，或用 ECJ_JAR=<ecj.jar 绝对路径> 指定 Eclipse 编译器" >&2
  exit 1
fi

VC=$(grep '^VERSION_CODE=' "$PROJ/version.properties" | cut -d= -f2)
VN=$(grep '^VERSION_NAME=' "$PROJ/version.properties" | cut -d= -f2)
if [ "${INCREMENT_VERSION:-0}" = "1" ]; then
  echo "===== [1/8] 显式递增版本号 ====="
  VC=$((VC + 1))
  IFS='.' read -r MAJOR MINOR PATCH <<< "$VN"
  VN="${MAJOR}.${MINOR}.$((PATCH + 1))"
  sed -i "s/^VERSION_CODE=.*/VERSION_CODE=$VC/" "$PROJ/version.properties"
  sed -i "s/^VERSION_NAME=.*/VERSION_NAME=$VN/" "$PROJ/version.properties"
  sed -i "s/android:versionCode=\"[0-9]*\"/android:versionCode=\"$VC\"/" "$PROJ/AndroidManifest.xml"
  sed -i "s/android:versionName=\"[^\"]*\"/android:versionName=\"$VN\"/" "$PROJ/AndroidManifest.xml"
  sed -i "s/VERSION_NAME = \"[^\"]*\"/VERSION_NAME = \"$VN\"/" "$PROJ/src/com/zhongnei/lanben/BuildConfig.java"
  sed -i "s/VERSION_CODE = [0-9]*/VERSION_CODE = $VC/" "$PROJ/src/com/zhongnei/lanben/BuildConfig.java"
else
  echo "===== [1/8] 使用固定版本号 ====="
fi
echo "本次版本: versionCode=$VC versionName=$VN"

if [ ! -f "$PROJ/res/mipmap-xxxhdpi/ic_launcher.png" ]; then
  echo "生成应用图标..."
  python3 "$PROJ/tools/make_icon.py"
fi

echo "===== [2/8] 编译资源 ====="
rm -rf "$PROJ/build/res" "$PROJ/build/classes" "$PROJ/build/dex" "$PROJ/gen"
rm -f "$PROJ/build/base.apk" "$PROJ/build/unsigned.apk" "$PROJ/build/aligned.apk"
mkdir -p "$PROJ/build/res" "$PROJ/build/classes" "$PROJ/build/dex" "$PROJ/gen"
RES_ZIP="$PROJ/build/res/compiled.zip"
"$BT/aapt2" compile --dir "$PROJ/res" -o "$RES_ZIP"

echo "===== [3/8] 链接资源并生成 R.java ====="
"$BT/aapt2" link \
  -o "$PROJ/build/base.apk" \
  -I "$PLATFORM/android.jar" \
  --manifest "$PROJ/AndroidManifest.xml" \
  -A "$PROJ/assets" \
  -R "$RES_ZIP" \
  --java "$PROJ/gen" \
  --min-sdk-version 21 \
  --target-sdk-version 34 \
  --version-code "$VC" \
  --version-name "$VN" \
  --auto-add-overlay

echo "===== [4/8] 编译 Java ====="
find "$PROJ/src" "$PROJ/gen" -name "*.java" > "$PROJ/build/sources.txt"
if [ -x "$JAVA_HOME_DIR/bin/javac" ]; then
  "$JAVA_HOME_DIR/bin/javac" -encoding UTF-8 -source 8 -target 8 \
    -classpath "$PLATFORM/android.jar" \
    -d "$PROJ/build/classes" \
    @"$PROJ/build/sources.txt"
else
  # 没有 JDK 的机器上退化为 ECJ（Eclipse 批量编译器），产物与 javac 等价可用。
  if [ ! -f "${ECJ_JAR:-}" ]; then
    echo "ECJ_JAR 指向的文件不存在：${ECJ_JAR:-}" >&2
    exit 1
  fi
  echo "使用 ECJ 编译：$ECJ_JAR"
  "$JAVA_HOME_DIR/bin/java" -jar "$ECJ_JAR" -encoding UTF-8 -source 1.8 -target 1.8 \
    -classpath "$PLATFORM/android.jar" \
    -d "$PROJ/build/classes" \
    @"$PROJ/build/sources.txt"
fi

echo "===== [5/8] 转换 DEX ====="
find "$PROJ/build/classes" -name "*.class" > "$PROJ/build/classes.txt"
"$BT/d8" --lib "$PLATFORM/android.jar" --min-api 21 \
  --output "$PROJ/build/dex" @"$PROJ/build/classes.txt"

echo "===== [6/8] 打入 DEX 并打包 ====="
cp "$PROJ/build/base.apk" "$PROJ/build/unsigned.apk"
(cd "$PROJ/build/dex" && zip -q "$PROJ/build/unsigned.apk" classes.dex)

echo "===== [7/8] 对齐 ====="
"$BT/zipalign" -p -f 4 "$PROJ/build/unsigned.apk" "$PROJ/build/aligned.apk"

echo "===== [8/8] 使用环境变量中的凭据签名 ====="
KEYSTORE="${ANDROID_KEYSTORE:-$PROJ/zhongnei.jks}"
: "${ANDROID_KEYSTORE_PASSWORD:?请设置 ANDROID_KEYSTORE_PASSWORD，不要把密码写入源码}"
: "${ANDROID_KEY_PASSWORD:?请设置 ANDROID_KEY_PASSWORD，不要把密码写入源码}"
if [ ! -f "$KEYSTORE" ]; then
  echo "签名文件不存在：$KEYSTORE" >&2
  exit 1
fi
OUTPUT="$PROJ/build/中内蓝本-v${VN}-signed.apk"
"$BT/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass env:ANDROID_KEYSTORE_PASSWORD \
  --key-pass env:ANDROID_KEY_PASSWORD \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out "$OUTPUT" \
  "$PROJ/build/aligned.apk"

"$BT/zipalign" -c 4 "$PROJ/build/aligned.apk"
"$BT/apksigner" verify --print-certs "$OUTPUT"
echo "===== 构建完成：$OUTPUT ====="
