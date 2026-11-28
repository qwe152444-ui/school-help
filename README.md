# 校园帮 (SchoolHelp)

面向安徽工程大学学生的 Android 校园生活助手：宿舍电费、课程表、专注学习。
原生 Kotlin + Jetpack Compose 实现，离线优先，数据保存在本机，无账号体系。

![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material3-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue)
![Release](https://github.com/qwe152444-ui/school-help/actions/workflows/release.yml/badge.svg)

---

## 功能特性

**宿舍电费**

- 实时余额查询，显示上次查询时间与失败原因。
- 三种图表：余额趋势折线、每日用电柱状、耗电热力网格，支持 7 天 / 30 天范围切换。
- 日均消耗与预计可用天数两项预估指标；数据不足时显示占位符，不给出臆测数值。
- 后台定时同步（每 6 小时一次）自动积累历史快照。
- 余额低于自定义阈值时推送系统通知，页面同步显示低余额标记。

**课程表**

- 周视图网格：左侧节次栏，右侧周一至周日七列，课程按节次纵向占格。
- 左右滑动切换周次，点击周次标签可直接跳转到指定周。
- 多套课表分组（主修 / 辅修 / 自定义），每组独立维护课程与学期开始日期。
- 手动录入课程，带星期 / 节次 / 周次合法性校验；删除前二次确认。
- 通过系统文件选择器导入 JSON / ICS 课表，支持导出当前分组为 JSON 备份。
- 兼容「拾光课程表」导出的 JSON 格式，可自动识别其学期开始日期。

**专注学习**

- 1 / 15 / 25 / 45 / 60 分钟番茄钟，今日与本周累计统计，单次记录列表。
- 统计只计入完整完成的时段，中途放弃不计入。

**桌面小组件**

- 基于 Jetpack Glance，可拖拽调整尺寸：小尺寸显示电费余额，大尺寸追加今日课程。
- 外观跟随 App 当前主题与深浅模式，数据在相关写操作后即时刷新。

**通用**

- 首页概览聚合电费余额与今日课程。
- 两套内置主题（档案站 / 蓝图）× 三态深浅模式（跟随系统 / 浅色 / 深色），
  正文对比度均 ≥ 7:1，支持系统「减少动态效果」设置。
- 应用内检查更新（GitHub Release），只提示新版本，不自动下载安装。
- 开源许可证清单由 AboutLibraries 在编译时自动扫描生成。
- 内置用户使用协议与隐私政策阅读页。

校园卡模块尚未接入真实接口，当前为明确标注「暂停接入」的占位页，不展示任何编造数据。

## 截图

截图放在 `docs/screenshots/`，命名与下表一致。

| 首页概览 | 宿舍电费 | 课程表 | 专注学习 |
|---|---|---|---|
| ![首页](docs/screenshots/home.png) | ![电费](docs/screenshots/electricity.png) | ![课表](docs/screenshots/schedule.png) | ![专注](docs/screenshots/focus.png) |

| 设置 | 桌面小组件 |
|---|---|
| ![设置](docs/screenshots/settings.png) | ![小组件](docs/screenshots/widget.png) |

## 下载安装

前往 [Releases](https://github.com/qwe152444-ui/school-help/releases) 下载最新的
`SchoolHelp-vX.Y.Z.apk`。Android 8.0（API 26）及以上可直接安装。

## 本地构建

环境要求：JDK 17、Android SDK Platform 34。

```bash
# 在仓库根目录创建 local.properties，写入本机 SDK 路径
# sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk

./gradlew assembleDebug          # 构建 debug APK
./gradlew testDebugUnitTest      # 运行单元测试
./gradlew installDebug           # 安装到已连接的设备
```

Windows 上使用 `gradlew.bat` 代替 `./gradlew`。产物位于
`app/build/outputs/apk/debug/app-debug.apk`。

## 数据与隐私

- 电费查询功能对接学校公开端点获取实时余额，历史快照仅保存在本地设备用于趋势分析。
- 应用不含账号体系，不上传个人数据，未集成第三方统计与广告 SDK。
- 请求频率受限：手动查询最短间隔 30 分钟，后台同步每 6 小时一次。
- 学校端点为明文 HTTP，网络安全配置只对该域名放行明文，其余域名仍禁止。
- 该端点不带鉴权，任何持有楼栋与房间号的人都可查询余额；应用不提供批量扫描房间的能力。
- 课表导入导出走系统文件选择器，不申请存储权限，也不访问应用私有目录之外的路径。

## 项目结构

```
app/src/main/java/com/schoolhelp/app/
├── core/        设计系统、数据库、本地偏好、小组件、通知、更新检查
├── feature/     home / electricity / schedule / focus / settings / about / campuscard
├── navigation/  Compose Navigation 路由与底部导航
├── di/          轻量依赖容器
└── work/        电费后台定时同步
```

架构说明、设计系统规范、数据模型与开发约定见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

## 发布流程

推送 `v*` 格式的 Git tag 会触发 GitHub Actions 自动构建并发布 Release：

```bash
git tag v0.1.0
git push origin v0.1.0
```

工作流使用 JDK 17 与 Android SDK 打包，把产物重命名为 `SchoolHelp-<tag>.apk`
并作为 Release 附件上传，应用内「检查更新」读取的正是同一仓库的 Release 列表。
当前未配置正式签名密钥，产物为 debug 签名包，详见
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) 的「构建与发布」一节。

## 免责声明

本项目为学生个人开发的非官方工具，与学校及任何第三方应用无隶属或合作关系。
电费与课表数据来自学校公开服务，准确性以学校官方系统为准；因数据延迟、接口变更或
使用本应用产生的任何后果，由使用者自行承担。

## 许可证

[MIT License](LICENSE)。第三方依赖各自的许可证见应用内「关于 → 开源许可证」。