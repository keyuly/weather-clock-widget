# 齐家家天气时钟（Weather Clock Widget）

一个面向小米 / Redmi 手机（HyperOS）的原生 Android 桌面小组件，仿照设计图把四组信息放进一个 4×2 桌面组件：

- 左上：公历日期、星期、24 小时制时间、农历日期与年月日干支（如「丙午马年 庚子月 丙子日 冬月二十」）
- 右上：当前天气、空气质量、当前温度 / 今日最高温，配昼夜天气图标
- 左下：今日步数、目标步数与达成率
- 右下：后退15s / 上一曲 / 播放暂停 / 下一曲 / 前进15s 五个媒体控制按钮（精确 ±15 秒定位）

点击小组件上的 **时间** 打开系统时钟、**日期** 打开系统日历、**天气区域** 打开系统天气应用 —— 与桌面自带天气时钟组件点开的目标一致（已适配小米 / HyperOS、华为、OPPO / 一加、vivo、三星及 AOSP / Google 原生应用）。若设备上找不到对应的系统应用，会自动回退到内置的时钟 / 月历 / 天气详情浮层，点击不会没有反应。

> 说明：设计图中的农历与干支文字是示意值。本组件使用真实日历算法计算，因此同一天显示的是 按天文历法计算的农历和干支，可能与示意图文字不同。

## 数据来源

| 内容 | 来源 | 是否需要密钥 |
| --- | --- | --- |
| 天气、最高温、天气代码 | [Open-Meteo Forecast API](https://open-meteo.com/en/docs) | 否（非商用免费） |
| 今日逐小时、未来 15 天预报 | Open-Meteo Forecast API（hourly / daily） | 否（非商用免费） |
| 空气质量 US AQI | [Open-Meteo Air Quality API](https://open-meteo.com/en/docs/air-quality-api) | 否（非商用免费） |
| 城市搜索 | [Open-Meteo Geocoding API](https://open-meteo.com/en/docs/geocoding-api) | 否 |
| 农历、干支、生肖 | [lunar-java](https://github.com/6tail/lunar-java)（本地计算） | 否 |
| 步数 | Android `TYPE_STEP_COUNTER` 传感器（本地读取） | 否 |
| 播放器控制 | Android `MediaSession` / 通知使用权（本地读取） | 否 |

应用只在设备本地保存：城市坐标、步数目标、当日计步基准、缓存的天气文本和播放状态。不上传个人数据，不含广告与统计 SDK。详见 [隐私政策](PRIVACY_POLICY.md)。

## 安装

直接打开[一键下载页](https://keyuly.github.io/weather-clock-widget/)下载，或从 [Releases](https://github.com/keyuly/weather-clock-widget/releases/tag/v1.0.10) 下载 `weather-clock-widget-v1.0.10.apk`。历史版本可在 Release 页面获取。适用于 Android 8.0+，已在 HyperOS 3 / Android 15 与 HyperOS 4 / Android 17 验证。

首次使用：

1. 首次打开应用会弹出「首次使用设置」向导，点「开始自动设置」后，应用会**一次性申请**定位、运动与健身、通知等运行时权限，并依次直接打开通知使用权、忽略电池优化、自启动等系统开关页 — 无需自己去设置里翻找。任何时候也可点首页「一键补全所有权限」重新检查。
2. 向导结束后计步服务会自动开启，设置城市与每日步数目标即可。
3. 在应用首页点「一键添加到桌面」。应用会先调用系统固定小组件接口；若桌面（如部分 HyperOS 3 / MIUI 版本）不响应该接口，会自动打开系统小组件列表，或弹出带图文步骤和快捷入口的对话框。
4. **小米 / HyperOS 特别注意**：标准安卓小组件通常收在「支持小部件应用」底部的「**安卓小部件**」分类中，不在首页小米小部件列表里；请下拉到底部或点「安卓小部件」再找「齐家家天气时钟」。部分版本入口为桌面编辑模式 →「添加小部件」→「全部 / 更多 / 其他」。

详细图文步骤与小米省电策略设置见 [安装指南](docs/安装指南.md)。

##  HyperOS 省电设置（重要）

为了让时间每分钟刷新、步数持续统计、音乐按钮长期可用，请在系统设置中：

- 应用管理 → 齐家家天气时钟 → 省电策略 → **无限制**
- 允许**自启动**、**关联启动**、**后台运行**
- 通知使用权保持开启
- 不要清除应用数据，否则当日步数基准会重置

系统若在锁屏或深度休眠时延迟刷新，属于 Android Doze 机制限制；解锁或亮屏后会立即补上。

## 自行编译

环境：JDK 17+（本项目使用 JDK 25 验证）、Android SDK Platform 37、Build Tools 36.0.0、Gradle 9.3.1（使用 wrapper）。在 Windows 上建议把项目放在纯 ASCII 路径，中文路径会导致 Android Gradle Plugin 的单元测试类加载失败（应用本身可正常编译）。

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

若想用自己的签名密钥发布：

```bash
export WC_KEYSTORE_PATH=/path/to/your.jks
export WC_KEYSTORE_PASSWORD=...
export WC_KEY_ALIAS=...
export WC_KEY_PASSWORD=...
./gradlew :app:assembleRelease
```

未设置环境变量时，release 包会使用 Android 标准 debug 签名，仍可直接安装，但不能用于应用商店发布。

## 目录结构

```
app/src/main/java/com/workbuddy/weatherclock/
├── MainActivity.kt                 设置与授权页面
├── widget/                         小组件渲染、定时刷新、按钮事件
├── data/                           偏好设置、天气请求、计步基准
├── service/                        计步前台服务、媒体会话监听
├── receiver/                       系统事件与时间闹钟
└── util/                           农历/干支、天气码与 AQI 映射
```

## 已知限制

- 步数依赖系统计步传感器；若设备不提供该传感器或权限被拒绝，步数显示为 0。
- 空气质量为 US AQI 分级，与国内部分城市 App 采用的国标 AQI 分级不完全一致。
- 天气每 15 分钟更新一次，时间每分钟更新一次；系统省电策略可能延迟刷新。
- 媒体控制需要目标播放器处于活动媒体会话中；部分只发送普通通知、不建立 MediaSession 的播放器无法控制。
- 点击跳转依赖设备上存在对应的系统应用；找不到时自动回退到内置浮层，内置天气详情需要联网，无网络时显示「获取失败，请检查网络后点重新加载」，不影响小组件本身的显示。

## 许可

[MIT](LICENSE)。Open-Meteo 数据按其[使用条款](https://open-meteo.com/en/terms)使用；lunar-java 为 MIT 许可。
