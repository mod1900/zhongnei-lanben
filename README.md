# 中内蓝本 · 中医内科学刷题

![版本](https://img.shields.io/badge/version-1.1.41-green)
![平台](https://img.shields.io/badge/platform-Android%205.0%2B-brightgreen)
![体积](https://img.shields.io/badge/APK-~540KB-blue)
![依赖](https://img.shields.io/badge/第三方依赖-0-success)
![许可](https://img.shields.io/badge/license-MIT-blue)

一款面向**中医内科学**复习的轻量级安卓刷题应用。纯原生实现、零第三方依赖、离线可用，内置章节精练题库，支持错题本、收藏与应用内更新。

<p align="center">
  <img src="docs/icon.png" width="160" alt="中内蓝本应用图标"/>
</p>

## ✨ 功能特性

| 模块 | 说明 |
| --- | --- |
| **章节题库** | 依据本学期教学进度，按「大类 → 具体病种」两级细分：6 大模块（脾胃/肝胆/肾系/血液/内分泌/肿瘤）→ 20 个病种（胃痛、呕吐、呃逆、腹痛、泄泻、痢疾、便秘、胁痛、黄疸、鼓胀、水肿、淋证、血证、内伤发热、虚劳、瘿病、消渴、汗证、积聚、癌病），共 **847 题**（仅 A1、A2 与病例分析题），每病种显示题数并可单独进入练习 |
| **三种考试题型** | A1 型题 405 / A2 型题 379 / 病例分析题 63，题型筛选与专项练习同步只保留这三类 |
| **详细解析** | 每题均附详细解析（源自十四五规划教材配套习题集），答完题即在下方展开，长文本自动换行完整显示 |
| **随机刷题** | 打乱**全部题目**顺序连续作答，不再限制题量，刷完为止 |
| **背题模式** | 直接展示题目 + 正确答案高亮 + 记忆要点解析，无需作答，快速浏览背诵；支持按大类 / 具体病种 / 全部 / 收藏 / 错题范围 |
| **答题卡选号** | 答题与背题界面均可一键弹出题号网格面板，标注当前 / 已答 / 答对 / 答错状态，点击即跳到指定题 |
| **答题判分** | 选项作答、即时判分、正确答案高亮、附详细解析；已答题目回看保留作答结果 |
| **错题本** | 答错自动收录，答对自动移出，针对性巩固薄弱点 |
| **我的收藏** | 题目一键收藏，集中复习重点难点 |
| **学习统计** | 已做题数、正确率、答对数、累计作答，实时统计；首页头部与章节页直接显示学习进度条 |
| **应用内更新** | 启动静默检查 + 手动检查，多下载源、SHA-256 校验、调起系统安装 |
| **进度记忆** | 学习数据本地持久化，退出重进不丢失 |

> v1.1.41 按期末考试题型精简题库：仅保留 **A1 型题 405 题、A2 型题 379 题、病例分析题 63 题**，共 **847 题**；原书中的 A3 病例组题、B 型配伍题、多选题、判断题、填空题、名词解释、简答题、问答题已全部移除。保留题目沿用原题号，已保存的进度、错题与收藏仍对应原题；已删除题目的旧记录会在首次启动时自动清理。题型筛选、按题型刷题与答题卡题型徽章同步改为 A1型题 / A2型题 / 病例分析题。
> v1.1.37 界面整体优化：统一图标块、胶囊标签、分区强调条与卡片描边体系，首页新增学习进度条，章节页按大类显示进度、病种行显示「已做 / 总数」，作答页顶栏改为「第 N/M 题 + ✓ 答对」并加入 160ms 切题淡入上移；颜色、圆角、间距、字号全部收敛到 `UI.java`，规范见 [界面规范](docs/界面规范.md)。本次仅调整视觉与交互，题库与学习记录格式不变。
> v1.1.32 已按用户提供的教学范围逐题核对，并修正三处内容问题；详见 [题库范围与内容核验](CONTENT_AUDIT.md)。公开文档不包含班级或其他排课身份信息。
> v1.1.33 修复更新误判：此前更新检测把当前版本写死，导致已是最新版本仍弹出“发现新版本”。现统一读取当前版本号，只有远端版本号严格更高才提示更新，相同版本显示“当前已是最新版本”。
> v1.1.35 补齐题库缺漏：原书 115 条名词解释此前只收了 10 条，现按原文逐条补入 105 条；水肿病案分析补 2 道（肾阳衰微、风水相搏），并修复一道黄疸病案题干缺失前半段病例的问题。题量 1671 → 1778，新增题目一律追加在题库末尾（ID 1672 起），原有 ID 不变，已保存的进度、错题与收藏不受影响。
> v1.1.34 全量复检题库与源码：客观题 1319 道、主观题 342 道逐题比对原书，答案与选项零错误；修复四处代码问题——升级后首页仍显示“发现新版本”、学习记录写入可变的集合对象、会话清除后仍回写残档、极端数据下正确答案文本可能越界；同时让 `build.sh` 在没有 JDK 的机器上自动改用 ECJ 编译。

## 🛠 技术栈

- **语言**：Java（源码兼容 Java 8）
- **最低系统**：Android 5.0（API 21），目标 Android 14（API 34）
- **UI**：原生 View 体系，代码构建界面，无 XML 布局、无 AndroidX 依赖；颜色/圆角/间距/字号集中在 `UI.java`（见 [docs/界面规范.md](docs/界面规范.md)）
- **存储**：SharedPreferences（答题记录 / 错题 / 收藏 / 统计）
- **网络**：HttpURLConnection（检查更新 / 下载 APK）
- **文件共享**：原生 ContentProvider（向系统安装器分享 APK，Android 7.0+ 兼容）
- **构建**：本地 SDK 工具链（aapt2 + javac/ECJ + d8 + zipalign + apksigner），完全离线可复现

> 之所以选择零依赖原生方案：体积小（含完整详细解析的 APK 约 825 KB）、启动快、构建稳定，不依赖任何远程 Maven 仓库，避免构建卡顿。

## 🚀 构建方法

### 环境要求

- JDK（建议 11+，本仓库在 JDK 20 验证通过）；若机器上只有 JRE、没有 `javac`，可用 `ECJ_JAR` 指定 Eclipse 编译器，脚本会自动切换
- Android SDK：`platforms;android-34`、`build-tools;34.0.0`、`platform-tools`
- 图标自动生成（可选）：Python 3 + Pillow + numpy

### 配置与构建

默认读取 `ANDROID_SDK_ROOT`（或 `ANDROID_HOME`）、API 34 和 Build Tools 34.0.0，也可用 `ANDROID_PLATFORM`、`ANDROID_BUILD_TOOLS` 覆盖。需要 JDK（含 `javac`，或用 `ECJ_JAR` 指定 Eclipse 编译器）和 `zip`。

```bash
# 默认使用 version.properties 中的固定版本，不会重复递增
ANDROID_SDK_ROOT=/path/to/android-sdk \
ANDROID_KEYSTORE=/path/to/zhongnei.jks \
ANDROID_KEYSTORE_PASSWORD='你的密钥库密码' \
ANDROID_KEY_PASSWORD='你的密钥密码' \
bash build.sh

# 只有 JRE、没有 javac 的机器：额外指定 ECJ（Eclipse 批量编译器）
ANDROID_SDK_ROOT=/path/to/android-sdk ECJ_JAR=/path/to/ecj.jar bash build.sh

# 仅在准备发布下一个补丁版本时显式递增
INCREMENT_VERSION=1 bash build.sh
```

构建流程：读取或显式递增版本号 → 资源编译 → 链接生成 R.java → Java 编译 → DEX → 打包 → zipalign 对齐 → apksigner 签名。

成品输出：`build/中内蓝本-v<版本号>-signed.apk`。

> 密钥库不入库，密码只从环境变量读取，不要写入脚本。若需创建新证书，可使用 `keytool -genkeypair`；但新签名不能保证覆盖安装原正式签名版本，请优先使用作者原有的正式发布证书。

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
  "versionCode": 18,
  "versionName": "1.1.16",
  "apkUrl": "https://.../zhongnei-lanben-1.1.16.apk",
  "apkUrls": ["主源", "备用源"],
  "sha256": "APK 的 SHA-256，用于下载后校验",
  "sizeBytes": 332609,
  "notes": "更新说明文案",
  "forceUpdate": false
}
```

> 详细设计与发布步骤见 [docs/应用内更新.md](docs/应用内更新.md)。

## 🔢 版本号规范

版本号记录在 `version.properties`，默认构建**保持固定版本**，只有显式执行 `INCREMENT_VERSION=1 bash build.sh` 才递增：

- `versionCode` 每次发布 +1（用于更新比对）；
- `versionName` 补丁号每次发布 +1（用于展示）。

递增时脚本会自动回写配置并同步到 `AndroidManifest.xml` 与 `BuildConfig.java`，无需手动修改。应用内所有版本号展示与更新比较均读取 `BuildConfig`，不要在代码中写死版本号；`UpdateCheckTest` 与 `PersistenceAuditTest` 会对这一点做回归检查。

## 📁 项目结构

```
zhongnei-lanben/
├── AndroidManifest.xml          # 清单（权限 / Activity / Provider）
├── build.sh                     # 可复现构建脚本（可选显式递增版本）
├── update.json                  # 应用内更新版本清单
├── version.properties           # 版本号配置
├── src/com/zhongnei/lanben/
│   ├── MainActivity.java        # 主界面（渐变头部 / 统计 / 功能入口 / 章节）
│   ├── QuizActivity.java        # 答题界面（判分 / 解析 / 收藏 / 答题卡选号）
│   ├── ReviewActivity.java      # 背题模式（看答案 / 翻页 / 选号）
│   ├── UI.java                  # 统一 UI 工具（圆角 / 渐变 / 按压态 / 徽章）
│   ├── Question.java            # 题目模型
│   ├── QuestionBank.java        # 内置题库（6 模块 847 题，A1 / A2 / 病例分析，含解析/参考答案）
│   ├── Store.java               # 学习数据存储
│   ├── UpdateInfo.java          # 更新信息模型
│   ├── UpdateManager.java       # 检查 / 下载 / 校验 / 安装
│   ├── VersionCheck.java        # 版本比较（纯 Java，可单元测试）
│   ├── UpdateFileProvider.java  # 原生文件共享 Provider
│   └── BuildConfig.java         # 构建配置（版本号注入）
├── res/                         # 资源（图标由脚本生成）
├── tools/make_icon.py           # 图标生成器（渐变 + 衬线字 + 书本线稿）
└── docs/                        # 功能说明 / 更新机制文档
```

## 📚 题库说明与免责声明

- 题库依据本学期教学进度（脾胃、肝胆、肾系、血液、内分泌、肿瘤六大模块）收录，源自**全国中医药行业高等教育"十四五"规划教材《中医内科学》配套习题集**；按期末考试题型只保留 **A1 型题 405、A2 型题 379、病例分析题 63，共 847 题**，原书其他题型（A3 病例组题、B 型配伍题、多选题、判断题、填空题、名词解释、简答题、问答题）已删除。题型按原书各病种 "A1型题 / A2型题" 小标题逐题归类，A1、A2 均适配为 A-D 四选项。
- A1 / A2 型题（客观题）即时判分；病例分析题为主观题，先自思再对照参考答案自评。所有题目均附原书解析或参考答案。
- A1 / A2 型题原书为 A-E 五选项，应用适配为 A-D 四选项（保留正确答案 + 3 个干扰项），解析已去除指向原选项字母的表述。
- 题目与解析仅用于个人复习自测，**不构成任何诊疗依据**；临床请以现行教材与指南为准。习题集版权归原出版方所有。
- 如需扩充题库，编辑 `QuestionBank.java` 中的 `add(...)` 条目后重新构建即可。

## 📦 发布流程

1. 修改代码 / 题库后运行回归测试，再用 `bash build.sh` 构建当前版本；准备下一补丁版时使用 `INCREMENT_VERSION=1 bash build.sh`；
2. 先推送源码，再将新 APK 上传到 GitHub Release（tag 与版本号一致）；
3. **确认 Release 中的 APK 能正常下载、且 SHA-256 与本地一致后**，再更新 `update.json` 的 `versionCode / versionName / apkUrl / sha256 / sizeBytes / notes`；
4. 推送后，旧版本用户即可收到应用内更新提示。

## 📄 License

MIT License，详见 [LICENSE](LICENSE)。
