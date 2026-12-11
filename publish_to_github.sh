#!/bin/bash
# 中内蓝本 · 一键发布到 GitHub
# 前置条件：已运行 `gh auth login` 完成 GitHub 认证
# 用法：bash publish_to_github.sh
set -euo pipefail

cd "$(dirname "$0")"

REPO_NAME="zhongnei-lanben"
DESCRIPTION="中内蓝本 · 中医内科学刷题安卓应用（章节练习 / 错题本 / 收藏 / 应用内更新，纯原生零依赖）"

# 1. 检查 gh 认证
if ! gh auth status &>/dev/null; then
  echo "❌ 未登录 GitHub，请先运行：gh auth login"
  exit 1
fi
OWNER=$(gh api user --jq .login)
echo "✔ GitHub 账号：$OWNER"

# 2. 读取版本号（以 version.properties 为准）
VERSION=$(grep '^VERSION_NAME=' version.properties | cut -d= -f2)
CODE=$(grep '^VERSION_CODE=' version.properties | cut -d= -f2)
APK="build/中内蓝本-v${VERSION}-signed.apk"
if [ ! -f "$APK" ]; then
  echo "❌ 未找到 $APK，请先运行 bash build.sh"
  exit 1
fi

# 3. 创建公开仓库（已存在则跳过）。公开是必须的：应用内更新依赖公开可访问的 update.json
echo "▶ 创建/检查仓库 $OWNER/$REPO_NAME ..."
if gh repo view "$OWNER/$REPO_NAME" &>/dev/null; then
  echo "✔ 仓库已存在"
else
  gh repo create "$OWNER/$REPO_NAME" --public --description "$DESCRIPTION"
  echo "✔ 仓库已创建"
fi

# 4. 初始化并推送源码与文档
if [ ! -d .git ]; then
  git init -b main
  git remote add origin "https://github.com/$OWNER/$REPO_NAME.git"
fi
git add -A
git commit -m "release: v${VERSION} (versionCode ${CODE})" || echo "（无变更可提交）"
git branch -M main
git push -u origin main
echo "✔ 源码与文档已推送"

# 5. 计算 APK 校验值并同步到 update.json（保证 update.json 与 APK 一致）
SHA=$(sha256sum "$APK" | cut -d' ' -f1)
SIZE=$(stat -c%s "$APK")
DL_URL="https://github.com/$OWNER/$REPO_NAME/releases/download/v${VERSION}/zhongnei-lanben-${VERSION}.apk"
NOTES="v${VERSION} 界面全面重做：底部弹出面板替代原生对话框，统一圆角卡片与配色层次；修复题目文字展示不全——清洗题库 PDF 残留硬换行（237 处），正文改为自动换行不限行数且不再拦截滚动。题库1671题，6大类20病种八种题型，均附答案或解析。"

cat > update.json <<EOF
{
  "versionCode": ${CODE},
  "versionName": "${VERSION}",
  "apkUrl": "${DL_URL}",
  "apkUrls": [
    "${DL_URL}"
  ],
  "sha256": "${SHA}",
  "sizeBytes": ${SIZE},
  "notes": "${NOTES}",
  "forceUpdate": false
}
EOF
git add update.json
git commit -m "chore: sync update.json for v${VERSION}" || true
git push origin main
echo "✔ update.json 已同步"

# 6. 创建 Release 并上传 APK（文件名需与 update.json 下载 URL 完全一致）
echo "▶ 创建 Release v${VERSION} 并上传 APK ..."
APK_RENAMED="build/zhongnei-lanben-${VERSION}.apk"
cp "$APK" "$APK_RENAMED"
if gh release view "v${VERSION}" &>/dev/null; then
  echo "✔ Release v${VERSION} 已存在，上传/更新 APK 资源"
  gh release upload "v${VERSION}" "$APK_RENAMED" --clobber
else
  gh release create "v${VERSION}" "$APK_RENAMED" \
    --title "v${VERSION}" \
    --notes "版本号：v${VERSION}（versionCode ${CODE}）\n\n${NOTES}\n\nAPK：zhongnei-lanben-${VERSION}.apk\nSHA-256：${SHA}\n大小：${SIZE} 字节\n\n更新说明见 update.json。"
  echo "✔ Release 已创建"
fi

echo ""
echo "✅ 发布完成！"
echo "   仓库：https://github.com/$OWNER/$REPO_NAME"
echo "   更新清单：https://raw.githubusercontent.com/$OWNER/$REPO_NAME/main/update.json"
echo "   下载：$DL_URL"
