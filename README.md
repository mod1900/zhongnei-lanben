# 中内蓝本 · 中医内科学刷题

![版本](https://img.shields.io/badge/version-1.1.12-green)
![平台](https://img.shields.io/badge/platform-Android%205.0%2B-brightgreen)
![体积](https://img.shields.io/badge/APK-~321KB-blue)
![依赖](https://img.shields.io/badge/第三方依赖-0-success)
![许可](https://img.shields.io/badge/license-MIT-blue)

一款面向**中医内科学**复习的轻量级安卓刷题应用。纯原生实现、零第三方依赖、离线可用，内置章节精练题库，支持错题本、收藏与应用内更新。

<p align="center">
  <img src="docs/icon.png" width="160" alt="中内蓝本应用图标"/>
</p>

## ✨ 功能特性

| 模块 | 说明 |
| --- | --- |
| **章节题库** | 依据本学期教学进度，按「大类 → 具体病种」两级细分：6 大模块（脾胃/肝胆/肾系/血液/内分泌/肿瘤）→ 20 个病种（胃痛、呕吐、呃逆、腹痛、泄泻、痢疾、便秘、胁痛、黄疸、鼓胀、水肿、淋证、血证、内伤发热、虚劳、瘿病、消渴、汗证、积聚、癌病），共 **1671 题**，每病种显示题数并可单独进入练习 |
| **八种题型** | 单选 1144 / 多选 105 / 判断 70 / 填空 114 / 名词解释 10 / 简答 84 / 问答 83 / 病案分析 61 |
| **详细解析** | 每题均附详细解析（源自十四五规划教材配套习题集），答完题即在下方展开，长文本自动换行完整显示 |
| **随机刷题** | 打乱**全部题目**顺序连续作答，不再限制题量，刷完为止 |
| **背题模式** | 直接展示题目 + 正确答案高亮 + 记忆要点解析，无需作答，快速浏览背诵；支持按大类 / 具体病种 / 全部 / 收藏 / 错题范围 |
| **答题卡选号** | 答题与背题界面均可一键弹出题号网格面板，标注当前 / 已答 / 答对 / 答错状态，点击即跳到指定题 |
| **答题判分** | 选项作答、即时判分、正确答案高亮、附详细解析；已答题目回看保留作答结果 |
| **错题本** | 答错自动收录，答对自动移出，针对性巩固薄弱点 |
| **我的收藏** | 题目一键收藏，集中复习重点难点 |
| **学习统计** | 已做题数、正确率、答对数、累计作答，实时统计 |
| **应用内更新** | 启动静默检查 + 手动检查，多下载源、SHA-256 校验、调起系统安装 |
| **进度记忆** | 学习数据本地持久化，退出重进不丢失 |

## 🛠 技术栈

- **语言**：Java（源码兼容 Java 8）
- **最低系统**：Android 5.0（API 21），目标 Android 14（API 34）
- **UI**：原生 View 体系，代码构建界面，无 XML 布局、无 AndroidX 依赖
- **存储**：SharedPreferences（答题记录 / 错题 / 收藏 / 统计）
- **网络**：HttpURLConnection（检查更新 / 下载 APK）
- **文件共享**：原生 ContentProvider（向系统安装器分享 APK，Android 7.0+ 兼容）
- **构建**：本地 SDK 工具链（aapt2 + javac + d8 + zipalign + apksigner），完全离线可复现

> 之所以选择零依赖原生方案：体积小（约 317 KB）、启动快、构建稳定，不依赖任何远程 Maven 仓库，避免构建卡顿。

## 🚀 构建方法

### 环境要求

- JDK（建议 11+，本仓库在 JDK 20 验证通过）
- Android SDK：`platforms;android-34`、`build-tools;34.0.0`、`platform-tools`
- 图标自动生成（可选）：Python 3 + Pillow + numpy

### 配置

修改 `build.sh` 顶部的 SDK 路径为你的本机路径：

```bash
SDK="/opt/android-sdk"                 # Android SDK 根目录
BT="$SDK/build-tools/34.0.0"           # build-tools 路径
PLATFORM="$SDK/platforms/android-34"   # 平台路径
```

### 一键构建

```bash
bash build.sh
```

构建流程：版本号自动递增 → 资源编译 → 链接生成 R.java → Java 编译 → DEX → 打包 → zipalign 对齐 → apksigner 签名。

成品输出：`build/中内蓝本-v<版本号>-signed.apk`。

> 首次构建前需生成签名证书（不入库，见 `.gitignore`）：
> ```bash
> keytool -genkeypair -keystore zhongnei.jks -alias zhongnei \
>   -keyalg RSA -keysize 2048 -validity 10000 \
>   -storepass <你的密码> -keypass <你的密码> \
>   -dname "CN=Zhongnei Lanben, OU=Study, O=Zhongnei, C=CN"
> ```
> 并同步修改 `build.sh` 中的 `--ks-pass` / `--key-pass`。

## 🔄 应用内更新

更新机制基于一个公开的 `update.json` 版本清单（托管于仓库 main 分支），内置**多源自动切换 + 友好降级**：

1. 应用启动时**静默检查**，或点击主页「检查更新」手动触发；
2. 依次从 jsDelivr CDN、GitHub raw、ghproxy 等**多个源**拉取 `update.json`，任一成功即采用；
3. 比对 `versionCode`，发现更高版本则弹出更新说明；
4. 用户确认后**多源下载** APK（含 CDN 镜像自动补充，主源失败自动切换），实时显示进度；
5. 下载完成后做 **SHA-256 + 大小校验**，防止文件损坏或被篡改；
6. 通过自定义 ContentProvider 生成 `content://` URI，调起系统安装器完成覆盖安装；
7. Android 8.0+ 自动引导开启「安装未知应用」权限；
8. **友好降级**：所有更新源不可达（断网 / 仓库未发布 / 域名被墙）时，不报错、不阻断使用，仅手动检查时温和提示当前版本可正常使用。

`update.json` 字段说明：

```json
{
  "versionCode": 13,
  "versionName": "1.1.11",
  "apkUrl": "https://.../zhongnei-lanben-1.1.11.apk",
  "apkUrls": ["主源", "备用源"],
  "sha256": "APK 的 SHA-256，用于下载后校验",
  "sizeBytes": 324417,
  "notes": "更新说明文案",
  "forceUpdate": false
}
```

> 详细设计与发布步骤见 [docs/应用内更新.md](docs/应用内更新.md)。

## 🔢 版本号规范

每次构建**强制递增版本号**（`version.properties`）：

- `versionCode` 每次构建 +1（用于更新比对）；
- `versionName` 补丁号每次构建 +1（用于展示）。

构建脚本会自动回写配置并同步到 `AndroidManifest.xml` 与 `BuildConfig.java`，无需手动修改。

## 📁 项目结构

```
zhongnei-lanben/
├── AndroidManifest.xml          # 清单（权限 / Activity / Provider）
├── build.sh                     # 一键构建脚本（版本号自动递增）
├── update.json                  # 应用内更新版本清单
├── version.properties           # 版本号配置
├── src/com/zhongnei/lanben/
│   ├── MainActivity.java        # 主界面（渐变头部 / 统计 / 功能入口 / 章节）
│   ├── QuizActivity.java        # 答题界面（判分 / 解析 / 收藏 / 答题卡选号）
│   ├── ReviewActivity.java      # 背题模式（看答案 / 翻页 / 选号）
│   ├── UI.java                  # 统一 UI 工具（圆角 / 渐变 / 按压态 / 徽章）
│   ├── Question.java            # 题目模型
│   ├── QuestionBank.java        # 内置题库（6 模块 1671 题，八种题型，含解析/参考答案）
│   ├── Store.java               # 学习数据存储
│   ├── UpdateInfo.java          # 更新信息模型
│   ├── UpdateManager.java       # 检查 / 下载 / 校验 / 安装
│   ├── UpdateFileProvider.java  # 原生文件共享 Provider
│   └── BuildConfig.java         # 构建配置（版本号注入）
├── res/                         # 资源（图标由脚本生成）
├── tools/make_icon.py           # 图标生成器（渐变 + 衬线字 + 书本线稿）
└── docs/                        # 功能说明 / 更新机制文档
```

## 📚 题库说明与免责声明

- 题库依据本学期教学进度（脾胃、肝胆、肾系、血液、内分泌、肿瘤六大模块）收录，源自**全国中医药行业高等教育"十四五"规划教材《中医内科学》配套习题集**，共 **1671 题**，覆盖原书全部八种题型：单选题 1144（A1 425 / A2 病例 359 / A3 病例组 176 / B 型配伍 184）、多选题 105、判断题 70、填空题 114、名词解释 10、简答题 84、问答题 83、病案分析题 61。
- 客观题（单选/多选/判断）即时判分；填空题对照各空参考答案；主观题（名词解释/简答/问答/病案分析）先自思再对照参考答案自评。所有题目均附原书解析或参考答案。
- 单选题原书为 A-E 五选项，应用适配为 A-D 四选项（保留正确答案 + 3 个干扰项），解析已去除指向原选项字母的表述；多选题保留 A-E 五选项。
- 题目与解析仅用于个人复习自测，**不构成任何诊疗依据**；临床请以现行教材与指南为准。习题集版权归原出版方所有。
- 如需扩充题库，编辑 `QuestionBank.java` 中的 `add(...)` 条目后重新构建即可。

## 📦 发布流程

1. 修改代码 / 题库后运行 `bash build.sh`（版本号自动递增）；
2. 将新 APK 上传到 GitHub Release（tag 与版本号一致）；
3. 更新 `update.json` 的 `versionCode / versionName / apkUrl / sha256 / sizeBytes / notes`；
4. 推送后，旧版本用户即可收到应用内更新提示。

## 📄 License

MIT License，详见 [LICENSE](LICENSE)。
