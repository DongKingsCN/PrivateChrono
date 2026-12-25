# 时隙（ShiXia）

一个只在 Android 本机工作的私密时长记录 App：**时隙**记录时长、管理历史、查看累计段位，并通过停止行为记录、每日打卡和通知栏计时帮助建立自己的节奏。

- **版本**：1.2（versionCode 2）
- **包名**：`com.privatechrono.app`
- **技术栈**：Kotlin + Jetpack Compose + Material 3
- **架构**：单 Activity（`MainActivity`）+ 5 个 Compose 页面
- **最低系统**：Android 7.0（API 24），`compileSdk / targetSdk = 35`
- **持久化**：单个 `SharedPreferences` + `org.json`，统一由 `LocalSessionStore` 管理
- **提醒**：WorkManager 每日周期任务
- **计时**：前台服务 + 通知栏系统 chronometer，服务类型为 `specialUse`
- **玻璃渲染**：本地集成的 PrismalAGSL 核心（MIT），API 24 使用 Compose 半透明磨砂回退
- **不使用**：Room、Hilt、网络库、第三方图表库、分析/广告 SDK

## v1.2 更新摘要

1. 应用更名为**时隙**，版本号提升到 1.2；使用提供的图片生成自适应与旧版启动图标。
2. 性别改为首次启动**必选且不可跳过**，去掉“暂不透露”和跳过入口；性别只控制可用模式，不参与统计计算。
3. 模式更名为**机长 / 矿工 / 仅记录时长**；男性可选机长 + 仅记录时长，女性可选矿工 + 仅记录时长，其他性别可选三种；性别变化导致当前模式失效时自动切换到仅记录时长。
4. 计时按钮与不足一秒提示按性别和模式动态显示；计时逻辑、时间戳和保存路径不变。
5. 原自律约定功能统一更名为**停止行为记录**；进行中的周期内保存任意模式的新记录都会触发破戒提示并结束周期，后续提醒取消，历史与打卡保留。
6. 新段位体系：青铜选手 / 初出茅庐 / 炉火纯青 / 熟练选手 / 斗宗强者 / 老司机；首页段位卡可打开完整段位列表。
7. 支持浅色 / 深色主题并持久化，所有页面、弹窗、底部导航和玻璃效果同步适配。
8. 首页计时卡、计时按钮、段位卡、底部导航与弹窗使用 PrismalAGSL 液态玻璃效果；设置页最左侧的 GitHub 图标指向 PrismalAGSL 组件仓库，旁边提供本应用仓库地址。
9. 新增前台计时服务与通知栏计时；移除 Material Icons 依赖，R8 压缩与资源收缩开启，持续优化 APK 体积。

## 功能

### 首次启动与性别

首次启动展示成年人使用边界、隐私说明和必选性别。必须选择性别并勾选同意后才能进入；没有任何跳过路径。

| 性别选项 | 可用模式 |
| --- | --- |
| 男 | 机长、仅记录时长 |
| 女 | 矿工、仅记录时长 |
| 非二元 / 跨男 / 跨女 / 性别流动 / 其他 | 机长、矿工、仅记录时长 |

- “其他”必须填写自定义描述，最多 30 字。
- 性别变化后，如果当前模式不再可用，自动切换到“仅记录时长”；历史记录保持原来的模式名称和数据。
- 性别只用于模式选择，不参与时长、段位、统计、日历或打卡计算。
- 旧版空性别会先进入“还差一步，选择你的性别”门禁页，原有记录不会被删除。

### 计时与通知栏

- 首页开始 / 停止计时，进程结束后根据 `activeStart` 恢复。
- 计时期间由前台服务维护常驻低重要性通知，通知栏用**系统 chronometer**显示经过时间；停止计时或记录保存后立即移除。
- Android 13+ 首次开始计时会申请 `POST_NOTIFICATIONS`；即使拒绝，计时仍可运行，但通知栏可能不可见。
- 前台服务使用 `START_STICKY`、`stopWithTask=false`，以降低应用在后台被系统过早回收的概率。极端情况下系统或用户仍可强制停止服务。
- 不足 1 秒不会保存，也不会触发破戒。

| 场景 | 开始 | 停止 | 不足一秒 |
| --- | --- | --- | --- |
| 男 + 机长 | 起飞！ | 降落 | 紧急迫降，不足一秒！ |
| 女 + 矿工 | 下矿！ | 返回地面 | 紧急停工，不足一秒！ |
| 仅记录时长 / 其他性别 | 开始计时 | 停止并保存 | 不足 1 秒，本次没有保存 |

### 停止行为记录（原自律约定）

- 支持 7 / 14 / 30 天周期、每日提醒时间、每日打卡。
- 进行中的周期内，**任何模式**保存新记录时都会结束当前周期，并显示：
  > 破戒，本次自律周期已结束。
- 结束后同时设置 `releasedAt` 和 `breachedAt`，取消 WorkManager 每日提醒；历史记录和打卡数据不删除。
- 判断逻辑不接收模式参数，因此切换机长 / 矿工 / 仅记录时长不能绕过破戒检查。
- 日历页保留进行中、已到期、已解除和已破戒状态；到期或解除后可以重新开始。
- 提醒由 WorkManager 调度，不是精确闹钟；设备省电、Doze 和厂商后台策略可能延迟或跳过提醒。

### 段位

段位只取决于全部已保存记录的累计时长（不足一分钟按分钟向下取整）：

| 累计分钟 | 段位 |
| --- | --- |
| 0 | 青铜选手 |
| 10 | 初出茅庐 |
| 60 | 炉火纯青 |
| 300 | 熟练选手 |
| 600 | 斗宗强者 |
| 600 分钟以上 | 老司机 |

**关于 600 分钟重复阈值的实现说明**：需求同时列出了“600 分钟 斗宗强者”和“600 分钟以上 老司机”，并注明“600分钟达到老司机，后续保持最高段位”。为避免 600 分钟时停留在非最高段位，当前实现按列表顺序以最后一项为准：**累计达到 600 分钟即显示老司机（最高段位）**。斗宗强者仍保留为完整段位列表中的 600 分钟里程碑；在 600 分钟之前的最近一次“下一段位”会指向斗宗强者。若后续需要把斗宗改成独立阈值，只需调整 `domain/Rank.kt`。

首页显示当前段位、累计时长和距下一段位分钟数；点击首页或统计页的段位卡可以打开完整段位列表，列表会高亮当前段位，并显示已达成 / 还差多少分钟。

### 主题与外观

- 设置页可切换浅色 / 深色主题，立即生效并写入 `themeMode`，重启后保持。
- 所有页面、弹窗、底部导航、系统栏图标和玻璃控制都随主题切换。
- 使用提供的角色图片生成启动图标；`mipmap-anydpi-v26` 使用自适应图标，旧系统使用兼容 PNG。

### 设置

- 外观、记录模式、性别、补充信息、隐私与权限。
- 设置页左上角 GitHub 图标打开 PrismalAGSL 开源组件仓库；同一页面的“开源与项目”区域提供本应用仓库地址。两个链接都会跳转到外部浏览器，应用本身不申请网络权限。
- 补充信息可清除，只删除对象、地点、备注三个字段，时长、模式、统计、段位和日历记录保留。
- 清除性别后会立即进入必选性别门禁，数据不会重置。

## 液态玻璃与兼容策略

PrismalAGSL 的上游 JitPack 版本要求 Kotlin 2.4.20、Compose 1.11、AGP 9.3.1 与 compileSdk 37，直接升级会替换 v1.0 已验证的工具链。因此 v1.2 采用以下兼容方案：

- 只引入 MIT 许可的核心渲染源码到 `app/src/main/java/com/styropyr0/prismal/`，不引入 JitPack 依赖，不升级 AGP / Kotlin / Compose；仅将 Kotlin 2.2 上下文参数辅助函数改写为显式参数。
- 保留 `minSdk 24`。API 24 使用普通 Compose 半透明磨砂表面；API 25–30 使用 Prismal Legacy 层；API 31–32 使用 RenderEffect；API 33+ 才使用完整 AGSL 折射。
- 低 RAM 设备强制使用 Legacy 层，避免为了玻璃效果牺牲稳定性。
- 只为后台壁纸建立一次 graphics layer，玻璃面板采样该层；不使用实时全屏模糊或多层重度折射。高档位玻璃效果集中在首页计时卡、计时按钮、段位卡、底部导航和弹窗，其他卡片保持轻量样式。
- 完整版权与修改说明见 [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) 和 [`licenses/`](licenses/)。

## 隐私设计

- Manifest **不声明 `INTERNET`**；CI 构建后会检查合并后的 APK 权限，出现 `INTERNET` 将直接失败。
- `android:allowBackup="false"`、`fullBackupContent="false"`，并通过 `data_extraction_rules.xml` 排除云备份和设备迁移。
- `MainActivity` 设置 `FLAG_SECURE`，禁止截屏和录屏；Compose 弹窗通过安全策略继承该限制。
- 所有数据存放在应用私有目录，使用一个 `SharedPreferences` 文件（`private_chrono_store`），通过 `org.json` 编码。
- 不接入分析或广告 SDK；不向任何服务器发送数据。
- 新增权限只有通知（`POST_NOTIFICATIONS`）和前台服务（`FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE`），全部用于本地提醒和计时。
- 卸载应用或清除应用数据会永久删除全部记录，应用内不提供云恢复。

> 说明：本地 `SharedPreferences` 依赖 Android 应用沙箱隔离，并没有额外的数据库层加密。设备锁屏、系统账户和物理设备安全仍然重要。

## 数据兼容与迁移

`LocalSessionStore` 是唯一的读写入口，主要键如下：

| 键 | 内容 |
| --- | --- |
| `sessions` | `Session` JSON 数组，倒序，最多 200 条；保留原模式存储值 `A` / `B` / `DURATION_ONLY` |
| `profile` | `{ "gender": "...", "customGender": "..." }` |
| `commitment` | 当前/最近一次停止行为记录；新增 `breachedAt` |
| `checkins` | `yyyy-MM-dd` 日期字符串数组 |
| `activeStart` | `{ "mode": "...", "startedAt": 毫秒 }`，用于进程恢复 |
| `onboardingDone` | 是否已完成首次同意流程 |
| `currentMode` | 当前选择的记录模式 |
| `themeMode` | `LIGHT` 或 `DARK` |

旧数据迁移规则：

- v1.0 的“男性 / 女性”迁移为“男 / 女”；“非二元 / 跨男 / 跨女 / 性别流动”原样保留。
- 旧版自定义性别文本迁移为“其他 + 自定义描述”，最多保留 30 字。
- 旧版空白性别不生成默认值，而是进入必选性别门禁；不会清空其他数据。
- 旧记录的 `A` / `B` 存储值保持兼容，只改变展示名称为机长 / 矿工。
- 旧偏好文件中的其他键不删除；首次读取时按需补齐 `themeMode`、`customGender` 等字段。

日期逻辑统一使用 `Calendar` / `SimpleDateFormat`，日期键为本地时区的 `yyyy-MM-dd`，可以直接按字符串比较。

## APK 体积策略

- 移除 `material-icons-extended`，所有界面图标改为约 18 个本地 vector drawable。
- 移除未使用的 Compose debug tooling、`ui-test-manifest` 和 `ui-tooling-preview`；只使用 release 需要的 `ui-util`。
- 启动图标使用按密度生成的 PNG，自适应背景使用单张位图，不再打包未使用的旧图标。
- Release 开启 `isMinifyEnabled = true` 与 `isShrinkResources = true`，保留 WorkManager、前台服务和 Prismal AGSL 资源所需的规则。
- 实际 APK 大小以 GitHub Actions 产物为准；CI 会保留 Debug 与签名 Release 两个 APK 供对比。

## 项目结构

```text
app/src/main/java/com/privatechrono/app/
├── MainActivity.kt                 # FLAG_SECURE、edge-to-edge、低 RAM 玻璃策略、Compose 根节点
├── data/
│   ├── Models.kt                   # Session / Profile / Commitment / ActiveStart / AppState / ThemeMode
│   └── LocalSessionStore.kt        # 唯一持久化入口（SharedPreferences + org.json）与迁移
├── domain/
│   ├── DateUtils.kt                # Calendar / SimpleDateFormat 日期与月历
│   ├── SessionLogic.kt             # 时长、结束会话、破戒检查、统计、200 条上限
│   ├── Rank.kt                     # 六段位阈值与进度
│   ├── CommitmentLogic.kt          # 停止行为记录状态、破戒、提醒是否活跃
│   ├── GenderLogic.kt              # 性别迁移、校验、模式映射
│   ├── TimerCopy.kt                # 动态计时文案
│   └── Formatting.kt               # 时长格式化
├── timer/
│   └── TimerService.kt             # 前台计时服务与通知栏 chronometer
├── reminder/
│   ├── NotificationHelper.kt       # 通知渠道、计时通知、权限入口
│   ├── ReminderScheduler.kt        # WorkManager 周期任务
│   └── ReminderWorker.kt           # 到点检查停止行为记录与今日打卡
└── ui/
    ├── AppViewModel.kt             # 状态快照、门禁、计时、主题和通知操作
    ├── PrivateChronoApp.kt         # 引导/性别门禁、玻璃背景、底部导航、补充信息弹窗
    ├── components/
    │   ├── Common.kt               # 通用卡片、模式选择器、性别选择器、玻璃弹窗辅助
    │   ├── Glass.kt                # Prismal 背景层、玻璃面板/按钮/弹窗与 API 24 回退
    │   └── RankOverview.kt         # 完整段位列表弹窗
    ├── screens/                    # Onboarding / RequiredGender / Home / History / Stats / Calendar / Settings
    └── theme/                      # 颜色、主题、字体、段位颜色
com/styropyr0/prismal/              # 本地集成的 PrismalAGSL 核心（MIT）
```

## 构建与签名

工作流位于 [`.github/workflows/android-build.yml`](.github/workflows/android-build.yml)。

推送到 `main`、提交 Pull Request 或手动触发时，在 `ubuntu-latest` 上执行：

1. `actions/checkout@v4` 检出代码。
2. `actions/setup-java@v4` 配置 Temurin JDK 17。
3. `android-actions/setup-android@v3` 配置 Android SDK，并安装：
   - `platform-tools`
   - `platforms;android-35`
   - `build-tools;35.0.0`
4. `gradle/actions/setup-gradle@v4` 配置 Gradle 缓存。
5. `./gradlew testDebugUnitTest` 执行单元测试。
6. `./gradlew assembleDebug` 构建 Debug APK。
7. 用 `aapt dump permissions` 检查合并后的 Debug APK，禁止出现 `INTERNET`。
8. 上传 Debug APK 与测试报告。
9. 如果配置了 Release 签名 Secrets：构建、用 `apksigner` 验证并上传**已签名** Release APK。
10. 如果没有配置签名 Secrets：构建并上传明确标记为 `unsigned` 的 Release APK，同时输出提示，**不会把未签名包称为已签名 Release**。

### 签名 Secrets

仓库 `DongKingsCN/PrivateChrono` 已配置以下四个 Secrets（密码不写入仓库、不写入本 README）：

| Secret | 说明 |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | `release.keystore` 的 Base64 文本 |
| `RELEASE_STORE_PASSWORD` | keystore 密码 |
| `RELEASE_KEY_ALIAS` | key alias |
| `RELEASE_KEY_PASSWORD` | key 密码 |

keystore 与凭据文件保存在仓库之外；`.gitignore` 忽略 `*.jks`、`*.keystore`、`keystore.properties`。CI 在 runner 临时目录中解码 Secret 生成 keystore，构建结束后丢弃。

### APK 下载位置

在 GitHub 仓库的 **Actions** 页面打开最近一次成功的 `Android Build` 运行，在页面底部的 **Artifacts** 区域下载：

| Artifact | 内容 |
| --- | --- |
| `app-debug-apk` | Debug APK，始终上传 |
| `app-release-signed-apk` | 已签名 Release APK，仅在四个 Secrets 均配置时上传 |
| `app-release-unsigned-apk` | 未签名 Release APK，仅在 Secrets 缺失时上传，不能直接安装 |
| `unit-test-reports` | 单元测试报告 |

v1.2 完成后应使用 `app-release-signed-apk` 中的 `app-release.apk`；v1.0 的旧 APK 仍保留在本地 `artifacts/` 中，不能当作 v1.2 使用。

## 单元测试

```bash
./gradlew testDebugUnitTest
```

当前测试覆盖：

- 六段位阈值、600 分钟临界与斗宗/老司机歧义、下一段位和进度
- 性别旧值迁移、七项必选选项、其他自定义 30 字上限、模式映射与失效回退
- 动态计时文案（男机长 / 女矿工 / 仅时长 / 其他性别）
- 破戒结束、提醒活跃窗口、三个模式循环均触发同一破戒检查、不足 1 秒不破戒
- 主题模式序列化往返，以及用内存 SharedPreferences 验证主题跨 Store 实例持久化
- 旧性别迁移落盘、空白性别不绕过门禁、自定义描述裁剪上限
- Manifest 隐私（无 `INTERNET` / `ACCESS_NETWORK_STATE`、关闭备份、前台服务与 specialUse 声明）、`FLAG_SECURE`、单存储入口、首次引导和性别门禁
- 通知栏计时服务（`START_STICKY`、`startForeground`、chronometer、ongoing）与 API 24 / 低 RAM 回退
- 发布构建开启 R8 和资源收缩、未打包 Material Icons 库
- 原有月历、日期、时长、统计、200 条上限和补充字段测试

自动化测试为 JVM 单元测试，不包含模拟器/真机 UI 测试；通知权限、后台计时、WorkManager 调度和玻璃渲染的实际效果需要在 Android 设备上验收。

## 已知限制

- WorkManager 的每日提醒不是精确闹钟；系统省电、Doze、厂商后台策略可能导致提醒延迟或错过。应用没有申请精确闹钟权限。
- 计时基于设备本地时钟（开始时间戳与当前时间差）；手动修改系统时间会影响本次计时结果。
- 前台服务 + 通知栏计时可以降低被回收概率，但不能对抗用户“强行停止”、卸载或极端的厂商后台清理策略；强制停止后重新打开应用仍会从本地恢复进行中的计时。
- 每次只允许一个进行中的计时；切换模式会同步到当前计时。
- 历史最多保留最新 200 条，超过后自动丢弃最旧记录；没有导出/导入功能。
- 数据未额外加密，只依赖 Android 应用沙箱；截图/录屏被阻止，但具有 root 权限或能直接访问应用私有目录的设备不受此保证。
- API 24 没有 Prismal 玻璃折射，只使用 Compose 半透明磨砂回退；低 RAM 设备强制 Legacy 层。
- 需求中 600 分钟同时对应“斗宗强者”和“老司机”，当前按“600 分钟达到老司机”的说明取最高段位；详见上文“段位”。
- 自动化测试是 JVM 单元测试，没有模拟器/真机 UI 测试；界面、通知权限和 WorkManager 的实际交互需要在 Android 设备上验收。

## 第三方许可

- PrismalAGSL 核心：MIT，Copyright (c) 2026 Saurav Sajeev。
- Material Icons：Apache License 2.0。
- GitHub 图标：Simple Icons，CC0 1.0；GitHub 名称与标志是 GitHub, Inc. 的商标。

完整文本与修改说明见 [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)、[`licenses/PrismalAGSL-MIT.txt`](licenses/PrismalAGSL-MIT.txt) 和 [`licenses/Apache-2.0.txt`](licenses/Apache-2.0.txt)。相同许可文本也打包在应用 `assets/licenses/` 中。
