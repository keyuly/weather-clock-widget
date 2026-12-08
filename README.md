# 天气时钟小组件（Weather Clock Widget）

一个面向小米 / Redmi 手机（HyperOS）的原生 Android 桌面小组件，仿照设计图把四组信息放进一个 4×2 桌面组件：

- 左上：公历日期、星期、24 小时制时间、农历日期与年月日干支（如「丙午马年 庚子月 丙子日 冬月二十」）
- 右上：当前天气、空气质量、当前温度 / 今日最高温，配昼夜天气图标
- 左下：今日步数、目标步数与达成率
- 右下：上一曲 / 播放暂停 / 下一曲媒体控制按钮

> 说明：设计图中的农历与干支文字是示意值。本组件使用真实日历算法计算，因此同一天显示的是 按天文历法计算的农历和干支，可能与示意图文字不同。

## 数据来源

| 内容 | 来源 | 是否需要密钥 |
| --- | --- | --- |
| 天气、最高温、天气代码 | [Open-Meteo Forecast API](https://open-meteo.com/en/docs) | 否（非商用免费） |
| 空气质量 US AQI | [Open-Meteo Air Quality API](https://open-meteo.com/en/docs/air-quality-api) | 否（非商用免费） |
| 城市搜索 | [Open-Meteo Geocoding API](https://open-meteo.com/en/docs/geocoding-api) | 否 |
| 农历、干支、生肖 | [lunar-java](https://github.com/6tail/lunar-java)（本地计算） | 否 |
| 步数 | Android `TYPE_STEP_COUNTER` 传感器（本地读取） | 否 |
| 播放器控制 | Android `MediaSession` / 通知使用权（本地读取） | 否 |

应用只在设备本地保存：城市坐标、步数目标、当日计步基准、缓存的天气文本和播放状态。不上传个人数据，不含广告与统计 SDK。详见 [隐私政策](PRIVACY_POLICY.md)。

## 安装

直接打开[一键下载页](https://keyuly.github.io/weather-clock-widget/)下载，或从 [Releases](https://github.com/keyuly/weather-clock-widget/releases/tag/v1.0.7) 下载 `weather-clock-widget-v1.0.7.apk`。历史版本可在 Release 页面获取。

首次使用：

1. 打开应用，点「授予权限」，允许位置、运动与健身、通知（Android 13+）。
2. 点「打开通知使用权」，在系统设置里允许本应用读取通知 — 这是控制音乐的必要权限。
3. 点「开启计步后台服务」。HyperOS 会提示后台运行，请选择允许。
4. 搜索并选择城市，或点「使用当前位置」。设置每日步数目标后保存。
5. 在应用首页点「一键添加到桌面」，按系统提示确认；若桌面不支持该功能，点「查看手动添加步骤」。手动路径：桌面空白处长按或双指捏合 → **小组件 / 窗口小工具** → 找到「天气时钟小组件」拖到桌面，必要时点列表里的「更多 / 其他」查找。应用首次打开且桌面还没有组件时会自动弹出图文引导。

详细图文步骤与小米省电策略设置见 [安装指南](docs/安装指南.md)。

##  HyperOS 省电设置（重要）

为了让时间每分钟刷新、步数持续统计、音乐按钮长期可用，请在系统设置中：

- 应用管理 → 天气时钟小组件 → 省电策略 → **无限制**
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

## 许可

[MIT](LICENSE)。Open-Meteo 数据按其[使用条款](https://open-meteo.com/en/terms)使用；lunar-java 为 MIT 许可。
