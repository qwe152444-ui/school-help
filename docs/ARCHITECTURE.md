# 架构与开发说明

本文档面向参与开发的贡献者，记录分层结构、设计系统规范、数据模型、外部接口约定与
构建发布流程。用户视角的功能介绍见根目录 [README](../README.md)。

## 1. 技术栈

| 领域 | 选型 | 版本 |
|---|---|---|
| 语言 / UI | Kotlin + Jetpack Compose + Material3 | Kotlin 2.0.21 / Compose BOM 2024.09.03 |
| 本地数据库 | Room（KSP） | 2.6.1 |
| 偏好存储 | DataStore Preferences | 1.1.1 |
| 网络 | OkHttp | 4.12.0 |
| 后台任务 | WorkManager | 2.9.1 |
| 桌面小组件 | Jetpack Glance | 1.1.1 |
| 许可证清单 | AboutLibraries | 11.2.3 |
| 构建 | AGP 8.5.2 / Gradle 8.14.8 / JDK 17 | compileSdk 34，minSdk 26，targetSdk 34 |

未引入 Hilt：项目规模小，使用手写容器 `di/AppContainer.kt` + `di/ViewModelFactories.kt`
装配，减少注解处理链路带来的构建复杂度。当前为单模块，未做 api/impl 拆分。

## 2. 分层

```
Compose Screen ── ViewModel ── Repository ──┬── Room DAO（快照 / 课程 / 分组 / 专注记录）
                                            ├── DataStore（偏好、激活分组）
                                            └── OkHttp（电费查询、GitHub Release）
```

约束：

1. UI 不直接访问 DAO 或 DataStore，Repository 是唯一数据入口。
2. 离线优先：界面只订阅本地缓存，网络刷新成功后写回缓存，再由 Flow 推给 UI。
3. 纯计算逻辑（用电量聚合、遥测指标、周次计算、分组策略、课表编解码、版本比较）与
   Android 框架解耦，放在独立对象里，由 JVM 单元测试覆盖。
4. Repository 写操作后通过 `OnDataChanged` 回调触发桌面小组件刷新，数据层不感知 Glance。

## 3. 设计系统

视觉语言为工业档案风：纸白底墨黑字、单一强调色、切角代替圆角、细线分区、无阴影渐变，
红色只用于删除动作。

- `core/designsystem/ThemeDefinition.kt`：主题 spec（颜色、切角、纹理密度、留白与动效倍率），
  内置「档案站」「蓝图」两套，各含浅色 / 深色两份完整配色，正文对比度均 ≥ 7:1。
- `ThemeLocal.kt`：`LocalSchoolHelpTheme` 是组件读取色值的唯一入口；`spacing()` 与
  `rememberScaledDuration()` 分别按主题倍率换算间距与动效时长，并在系统开启
  「减少动态效果」（`ANIMATOR_DURATION_SCALE == 0`）时把时长强制归零。
- `EndfieldPrimitives.kt`：`EndfieldTopBar`（面包屑顶栏）、`EndfieldPanel`（切角容器 +
  模块编号）、`EndfieldBackgroundGrid`（背景工程纹理，在 `NavGraph` 统一铺设）、
  `EndfieldBottomBar`（1dp 分割线 + 2dp 强调色选中指示条）。
- `Components.kt`：`EndfieldButton`（按压缩放 0.96 + 按下态边框 + 触觉反馈三重反馈，
  `SchoolHelpButton` 委托到它）、`RecordRow`、`BigNumberDisplay`、`SectionHeader`、
  `StatusMark`（实线=生效 / 虚线=后台 / 强调色块=需留意）。

主题是**编译时注册**：新增主题需实现 `SchoolHelpThemeDefinition` 并在 `ThemeRegistry`
注册后一起编译，不支持运行时下载主题包。

页面过渡：二级页面（关于 / 开源许可证 / 用户协议 / 隐私政策）在 `NavGraph` 配置水平滑入
淡入、返回时向右滑出，时长 220ms。局部操作（新增课程、管理课表）使用 `ModalBottomSheet`
底部抽屉而非整页跳转，标题复用触发按钮文案，眉标给出完整来源路径。

## 4. 数据模型

Room 数据库 `schoolhelp.db`，当前版本 2。

| 表 | 说明 |
|---|---|
| `electricity_snapshot` | 一次余额查询的快照（楼栋、房间、余额、返回码、原始文案、时间戳） |
| `course` | 课程，`groupId` 指向课表分组，`weeks` 为逗号分隔周次 |
| `schedule_group` | 课表分组，各自持有学期开始日期 |
| `focus_session` | 一次专注记录（开始时间、时长、是否完成） |

v1 → v2 迁移新建 `schedule_group` 并插入默认分组，`course` 增加 `groupId` 列（默认 1），
老数据不丢失。旧版全局学期开始日期由应用层 `LegacySemesterStartMigration` 一次性搬入默认分组。

DataStore 键集中在 `core/datastore/PrefKeys.kt`：宿舍楼栋 / 房间、低余额阈值、
激活课表分组、主题 id 与深浅模式。多字段写入一律用单次 `edit {}` 事务，
避免订阅方读到「楼栋已更新、房间号还是旧值」的中间态。

## 5. 电费接口约定

- 对接学校公开端点获取实时余额，匿名可调用，不需要登录态。
- **节流**：手动查询最短间隔 30 分钟（`ElectricityRepository.MIN_REFRESH_INTERVAL_MILLIS`），
  后台周期任务 6 小时一次，`force=true` 只用于用户主动点击查询。
- **明文流量**：学校端点为 HTTP，`res/xml/network_security_config.xml` 只对该域名放行明文，
  其余域名仍禁止。
- **数据语义**：接口只返回当前余额，没有逐笔明细。应用内的「用电记录」是本机快照按时间
  排列的历史，不是学校账单。充值当天无法从净余额反推用电量，图表中标记为灰色而非编造数值。
- 日均消耗只统计非充值天；预计可用天数 = 当前余额 ÷ 日均消耗，任一输入缺失时返回 `null`，
  UI 显示 `--`。
- 图表数据固定拉取最近 30 天窗口，7 / 30 天切换在 UI 层切片，不重新请求网络。

## 6. 课程表实现要点

- 周次由 `WeekCalculator` 按分组学期开始日期计算；周视图用 `HorizontalPager`
  （相对当前周 ±260 周的固定窗口）支持滑动，与「上一周 / 下一周 / 跳转」双向同步。
- 分组的删除与切换决策在 `ScheduleGroupPolicy.kt` 的纯函数里：至少保留一个分组，
  删除激活分组时自动切到剩余分组，分组下的课程一并清理。
- 学期开始日期用 Material3 `DatePickerDialog` 按分组单独设置，入口在「管理课表」抽屉。
- 导入支持本应用 JSON、「拾光课程表」导出 JSON、ICS 三种格式，按文件内容而非扩展名判别。
  导入会替换同一分组内上一次「导入来源」的课程，手动录入的课程不受影响。
- 导出走系统「创建文档」选择器（SAF），不申请存储权限。
- 新增课程表单先校验星期 1–7、节次 1–10、开始不晚于结束，非法输入直接报错而不是静默接受。

## 7. 桌面小组件

- Glance 渲染，`SizeMode.Responsive` 提供约 2×2 与 4×2 两档布局，按 `LocalSize` 宽度切换。
- 颜色由 `WidgetTheme` 从同一份 DataStore 重新解析（Glance 组合树读不到 Compose 的
  CompositionLocal）；「跟随系统」用 `Configuration.uiMode` 判断。
- 内容筛选 / 排序 / 截断逻辑在 `WidgetContentFormatter` 纯函数里，由单元测试覆盖。
- 刷新策略：Repository 写操作后触发一次 `WidgetUpdater.requestUpdate`，小组件不常驻轮询；
  刷新失败被静默吞掉，不影响核心数据写入的成败状态。

## 8. 测试与已知约束

单元测试位于 `app/src/test`，覆盖余额解析、用电量聚合、遥测指标、热力分级、周次计算、
分组策略、课表导入导出、小组件内容格式化、日期边界与版本比较等纯逻辑。

```bash
./gradlew testDebugUnitTest
./gradlew compileDebugKotlin
```

开发中需要注意的既有约束：

1. Compose BOM 锁定 2024.09.03，`ExposedDropdownMenu` 不能单独 import，`menuAnchor()`
   只有无参版本；查 API 文档需对应版本，不能直接套用最新签名。
2. `GenericShape` 的 lambda 第二参数是 `LayoutDirection` 而非 `Density`，dp→px 需显式传入。
3. Material Icons 需要 `material-icons-extended`，不是 `-core`。
4. Android 单元测试中 `org.json.*` 是空壳实现，`testImplementation` 引入真实
   `org.json:json` 覆盖，无需 Robolectric。
5. 构造测试用「天」时间戳必须按本地时区零点对齐（`DateBoundaries.startOfTodayMillis`），
   裸算 `days * 86400000` 是 UTC 对齐的，会与被测代码的 `Calendar` 判断跨天错位。
6. `FlowRow` 需要 `@OptIn(ExperimentalLayoutApi::class)`；`HorizontalPager` 需要
   `@OptIn(ExperimentalFoundationApi::class)`。
7. Glance 的 `actionStartActivity` 需显式传 `Intent`；`weight()` 是 Compose 的
   Row/Column 作用域扩展，不能作为独立 import。
8. AGP 8+ 需显式 `buildFeatures { buildConfig = true }` 才能读 `BuildConfig.VERSION_NAME`。
9. Android 13+ 发通知需运行时申请 `POST_NOTIFICATIONS`，已在 `MainActivity` 启动时请求。
10. 水平按钮组里的文字必须 `maxLines=1, softWrap=false`，否则窄屏上会被压成竖排。

## 9. 构建与发布

`.github/workflows/release.yml` 在推送 `v*` tag 时触发：

1. `actions/checkout` 拉取代码；
2. `actions/setup-java` 安装 Temurin JDK 17；
3. `android-actions/setup-android` 安装 Android SDK，并补齐 Platform 34 / Build-Tools 34；
4. `gradle/actions/setup-gradle` 提供 Gradle 缓存，执行 `./gradlew assembleDebug`；
5. 产物重命名为 `SchoolHelp-<tag>.apk`；
6. `softprops/action-gh-release` 创建对应版本的 Release 并上传 APK 附件。

两处 CI 专属适配，改动流水线时不要删掉：

- `setup-android` 的 `packages` 默认值含 `tools`，该包已从 Google 仓库下架，沿用默认值会让
  这一步直接失败，因此显式指定为 `platform-tools platforms;android-34 build-tools;34.0.0`。
- `settings.gradle.kts` 为本地开发优先配置了国内 Maven 镜像，海外 runner 访问这些镜像会失败
  并导致插件解析不到。构建命令通过 `--init-script .github/ci-init.gradle` 在 CI 中把仓库
  替换为 google / mavenCentral / gradlePluginPortal，项目自身的构建脚本保持不变。

应用内「关于 → 检查更新」读取同一仓库的 `releases/latest`，用 `VersionComparator`
比较 tag 与 `BuildConfig.VERSION_NAME`，只提示新版本并跳转 Release 页面，
不请求安装未知来源应用的权限。仓库必须保持公开，匿名调用该 API 才能成功。

**签名说明**：仓库当前没有配置正式签名密钥，工作流构建的是 debug 变体，产物由 CI
生成的 debug keystore 签名。该密钥每次运行都可能不同，因此跨版本覆盖安装可能因签名
不一致而失败，需要卸载后重装。若要提供稳定的升级体验，应在仓库 Secrets 中配置正式
keystore（Base64）、口令与别名，并在 `app/build.gradle.kts` 增加对应的 `signingConfig`，
再把工作流的构建任务切换为 `assembleRelease`。密钥文件不要提交进仓库。

## 10. 暂停的模块

校园卡余额与消费记录尚未确认可用的真实接口，模块保留占位实现并明确标注「暂停接入」。
在接口确认前不展示任何编造字段或模拟数据。