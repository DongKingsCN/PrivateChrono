# 私享时光（Private Chrono）

一个只在 Android 本机工作的私密时长记录 App：记录时长、管理历史、查看累计段位，并通过自律日历、立约和每日提醒帮助建立自己的节奏。

- **技术栈**：Kotlin + Jetpack Compose + Material 3
- **架构**：单 Activity（`MainActivity`）+ 5 个 Compose 页面
- **最低系统**：Android 7.0（API 24），`targetSdk = 35`
- **持久化**：单个 `SharedPreferences` + `org.json`，统一由 `LocalSessionStore` 管理
- **提醒**：WorkManager 每日周期任务
- **不使用**：Room、Hilt、网络库、第三方图表库、分析/广告 SDK

## 功能

1. **首次启动边界确认**：展示成年人使用边界与隐私说明，必须勾选同意后才能进入。
2. **性别自我描述**：女性 / 男性 / 非二元 / 自定义，可“暂不填写”，可在设置中编辑或清除；不参与任何计算。
3. **三种记录模式**：模式 A、模式 B、仅记时长。可随时切换；切换会同步到正在进行的计时，历史记录模式不变。
4. **首页计时**：开始/停止，进程结束后从本地恢复计时；不足 1 秒不保存。
5. **停止后的补充信息**：停止时先保存时长，再弹出可选的对象、地点、备注；可直接跳过。
6. **历史记录**：倒序展示，最多保留 200 条，单条删除、全部清空。
7. **统计**：总次数、总时长、平均时长，按模式筛选，最近 7 条迷你柱状图。
8. **本地段位**：按全部记录累计分钟计算  
   青铜 0 / 白银 60 / 黄金 180 / 铂金 360 / 钻石 720 / 大师 1440 / 宗师 2880 分钟。
9. **自律日历**：月份切换、记录圆点、打卡勾选、今日高亮；**只有“今天”允许打卡或取消**，其他日期只能查看。
10. **立约**：7 / 14 / 30 天；WorkManager 每日提醒；显示进行中/已到期/已解除状态；可修改提醒时间、解除立约；支持通知权限申请与通知设置入口。
11. **设置**：切换模式、清除性别、清除全部补充字段。

补充字段只影响历史卡片和详情弹窗，不参与时长、段位、统计和日历标记。

## 隐私设计

- 应用源码的 Manifest **不声明 `INTERNET` 权限**；CI 构建后会检查合并后的 APK 权限，出现 `INTERNET` 将直接失败。
- `android:allowBackup="false"`，`fullBackupContent="false"`，并通过 `data_extraction_rules.xml` 排除云备份和设备迁移。
- `MainActivity` 设置 `FLAG_SECURE`，禁止截屏和录屏。
- 所有数据存放在应用私有目录，使用一个 `SharedPreferences` 文件（`private_chrono_store`），通过 `org.json` 编码。
- 不接入分析或广告 SDK；不向任何服务器发送数据。
- 卸载应用或清除应用数据会永久删除全部记录，应用内不提供云恢复。

> 说明：本地 `SharedPreferences` 依赖 Android 应用沙箱隔离，并没有额外的数据库层加密。设备锁屏、系统账户和物理设备安全仍然重要。

## 本地数据结构

`LocalSessionStore` 是唯一的读写入口，主要键如下：

| 键 | 内容 |
| --- | --- |
| `sessions` | `Session` JSON 数组，倒序，最多 200 条 |
| `profile` | `{ "gender": "..." }` |
| `commitment` | 当前/最近一次立约（开始日期、天数、提醒时间、解除时间） |
| `checkins` | `yyyy-MM-dd` 日期字符串数组 |
| `activeStart` | `{ "mode": "...", "startedAt": 毫秒 }`，用于进程恢复 |
| `onboardingDone` | 是否已完成首次同意流程 |
| `currentMode` | 当前选择的记录模式 |

日期逻辑统一使用 `Calendar` / `SimpleDateFormat`，日期键为本地时区的 `yyyy-MM-dd`，可以直接按字符串比较。

## 项目结构

```text
app/src/main/java/com/privatechrono/app/
├── MainActivity.kt                 # FLAG_SECURE、edge-to-edge、Compose 根节点
├── data/
│   ├── Models.kt                   # Session / Profile / Commitment / ActiveStart / AppState
│   └── LocalSessionStore.kt        # 唯一持久化入口（SharedPreferences + org.json）
├── domain/
│   ├── DateUtils.kt                # Calendar / SimpleDateFormat 日期与月历
│   ├── SessionLogic.kt             # 时长、排序、200 条上限、统计
│   ├── Rank.kt                     # 段位阈值与进度
│   ├── CommitmentLogic.kt          # 立约状态
│   └── Formatting.kt               # 时长格式化
├── reminder/
│   ├── NotificationHelper.kt       # 通知渠道、权限、通知设置入口
│   ├── ReminderScheduler.kt        # WorkManager 周期任务
│   └── ReminderWorker.kt           # 到点检查立约与今日打卡
└── ui/
    ├── AppViewModel.kt             # 状态快照与操作
    ├── PrivateChronoApp.kt         # 首次引导门禁 + 底部导航 + 补充信息弹窗
    ├── components/Common.kt        # 通用卡片、模式选择器、性别输入等
    ├── screens/                    # Onboarding / Home / History / Stats / Calendar / Settings
    └── theme/                      # 颜色、字体、形状、段位颜色
```

## GitHub Actions 云端构建

工作流位于 [`.github/workflows/android-build.yml`](.github/workflows/android-build.yml)。

每次推送到 `main`、提交 Pull Request 或手动触发时，在 `ubuntu-latest` 上执行：

1. `actions/checkout@v4` 检出代码。
2. `actions/setup-java@v4` 配置 Temurin JDK 17。
3. `android-actions/setup-android@v3` 配置 Android SDK，并明确安装：
   - `platform-tools`
   - `platforms;android-35`
   - `build-tools;35.0.0`
4. `gradle/actions/setup-gradle@v4` 配置 Gradle 缓存。
5. `./gradlew testDebugUnitTest` 执行单元测试。
6. `./gradlew assembleDebug` 构建 Debug APK。
7. 用 `aapt dump permissions` 检查合并后的 Debug APK，禁止出现 `INTERNET`。
8. 上传 Debug APK。
9. 如果配置了 Release 签名 Secrets：构建、用 `apksigner` 验证并上传**已签名** Release APK。
10. 如果没有配置签名 Secrets：构建并上传明确标记为 `unsigned` 的 Release APK，同时输出提示，**不会把未签名包称为已签名 Release**。

### 签名 Secrets

只有以下四个 Secrets 全部存在时，工作流才会生成签名 Release：

| Secret | 说明 |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | `release.keystore` 的 Base64 文本 |
| `RELEASE_STORE_PASSWORD` | keystore 密码 |
| `RELEASE_KEY_ALIAS` | key alias |
| `RELEASE_KEY_PASSWORD` | key 密码 |

keystore **不得提交到仓库**；`.gitignore` 已忽略 `*.jks`、`*.keystore`、`keystore.properties`。CI 会在 runner 的临时目录中解码 Secret 生成 keystore，构建结束后丢弃。

生成示例（在装有 JDK 的机器上执行）：

```bash
keytool -genkeypair -v \
  -keystore release.keystore \
  -alias privatechrono \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

PowerShell 转 Base64：

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.keystore")) |
  Set-Content -LiteralPath release.keystore.b64 -NoNewline
```

把 `release.keystore.b64` 的全部内容保存为 `RELEASE_KEYSTORE_BASE64`，并另外配置密码、alias。之后删除本地的 `.b64` 文件并妥善保管 keystore；泄露 keystore 或密码会导致签名身份被冒用。

### APK 下载位置

在 GitHub 仓库的 **Actions** 页面打开最近一次成功的 `Android Build` 运行，在页面底部的 **Artifacts** 区域下载：

| Artifact | 内容 |
| --- | --- |
| `app-debug-apk` | Debug APK，始终上传 |
| `app-release-signed-apk` | 已签名 Release APK，仅在四个 Secrets 均配置时上传 |
| `app-release-unsigned-apk` | 未签名 Release APK，仅在 Secrets 缺失时上传，不能直接安装 |
| `unit-test-reports` | 单元测试 HTML 报告 |

Debug APK 使用 Android debug key 签名，仅适合测试安装；正式分发应使用签名 Release。

## 单元测试

```bash
./gradlew testDebugUnitTest
```

当前测试覆盖：

- 段位阈值、边界和进度计算
- 不足 1 秒不保存、模式筛选、平均时长、最近 7 条、200 条上限
- 月历生成、跨月/跨年日期计算、次日毫秒数
- 立约进行中/到期/解除状态与打卡统计
- 时长格式化
- Manifest 隐私配置（无 `INTERNET`、关闭备份、排除数据迁移）、`FLAG_SECURE`、单存储入口与首次引导门禁

## 已知限制

- WorkManager 的每日提醒不是精确闹钟；系统省电、Doze、厂商后台策略可能导致提醒延迟或错过。应用没有申请精确闹钟权限。
- 计时基于设备本地时钟（开始时间戳与当前时间差）；手动修改系统时间会直接影响本次计时结果。
- 每次只允许一个进行中的计时；切换模式会同步到当前计时。
- 历史最多保留最新 200 条，超过后自动丢弃最旧记录；没有导出/导入功能。
- 数据未额外加密，只依赖 Android 应用沙箱；截图/录屏被阻止，但具有 root 权限或能直接访问应用私有目录的设备不受此保证。
- 没有配置 Release 签名 Secrets 时，只能得到 Debug APK 和未签名 Release APK，后者无法直接安装。
- 自动化测试是 JVM 单元测试，没有模拟器/真机 UI 测试；界面、通知权限和 WorkManager 的实际交互需要在 Android 设备上验收。
