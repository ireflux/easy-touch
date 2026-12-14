# 原 APK 分析记录

> 说明：原 APK 及解包/反编译产物（`analysis/`）仅用于本地研究，不包含在本仓库中。

## 目标

- 文件：`easytouch_297964.apk`
- SHA-256：`01f3ff0dfb1e9e2681566fabc07a141ea23b73a8c58ded175b024b56ee1a0aa7`
- 包名：`com.shere.assistivetouch`
- 版本：4.6.1（versionCode 4060100）
- minSdk：15；targetSdk：25（Android 7.1）
- 大小：4.59 MB

REA 签名/结构检查：`inspect_apk_signature` 记录了 APK 摘要与 v2/v3 声明；未进行密码学验签，也未执行 APK。该结果只说明文件声明与摘要，不构成信任判断。

## 解包与反编译

```bash
apktool d -f -o analysis/apktool easytouch_297964.apk
jadx -d analysis/jadx --no-res -e easytouch_297964.apk
```

- 资源布局 131 个；smali 文件 5,955 个；JADX Java 文件 568 个。
- 代码明显混淆，JADX 输出包含 `com.shere.easytouch.module.service.model.a.*` 等混淆类。
- REA 的 JADX provider 需要独立的 `jadx-headless-mcp` JAR（`REA_JADX_MCP_JAR`），本机未配置；因此 Android 代码分析改用本机 JADX CLI，REA 仅用于签名/结构核验。

## 应用结构（manifest）

- Application：`com.shere.easytouch.application.ETApplication`
- 主入口：`SplashActivity` → `ClientMainActivity`
- 悬浮层：`EasyTouchService`（独立进程 `:com.shere.assistivetouch.service`）
- 无障碍：`EasyTouchAccessibilityService`
- 常驻/保活：`KeepAliveService`、`JobSchedulerService`
- 主题商店/预览：`ThemeShopActivity`、`ThemePreviewActivity`、`MyThemeActivity`、`ClipPictureActivity`
- 功能页：`AdvanceSettingActivity`、`DisplaySettingActivity`、`GestureSettingActivity`、`MainPanelSelectActivity`
- 通知/搜索/相机/截屏/清理等大量辅助组件
- 第三方：友盟统计（UMENG_APPKEY）、Adjust、Bugly、腾讯信鸽推送、GCM/Firebase、Retrofit、ButterKnife
- Native：`libxguardian.so`、`libtpnsSecurity.so`（加固/推送）
- Assets：`keyexecutor.jar`、`myapp_process`（插件化/进程保活痕迹）、主题图标 XML、预设收藏与通知应用列表

原 manifest 声明 100+ 权限，包括 READ_CONTACTS、READ_CALL_LOG、CALL_PHONE、CAMERA、READ/WRITE_EXTERNAL_STORAGE、ACCESS_FINE_LOCATION、READ_LOGS、GET_TASKS、WRITE_SECURE_SETTINGS、INTERACT_ACROSS_USERS 等。

## 核心功能还原

| 模块 | 观察到的实现/行为 |
|---|---|
| 悬浮球 | WindowManager + SYSTEM_ALERT_WINDOW；位置、大小、透明度、贴边、隐藏、屏幕锁定/键盘规避 |
| 面板 | 3×3 网格、ViewPager 多页、页面指示点；284dp 面板；可配置动作 |
| 系统动作 | 无障碍服务 + 反射/root 兜底；Home/Back/Recent/通知/电源/锁屏/截屏 |
| 音量/亮度 | 面板内二级页；AudioManager 与 Settings.System |
| 动作库 | 应用、联系人、电话、短信、邮件、相机、手电筒、清理、开关（Wi-Fi/蓝牙/GPS/同步/飞行模式）、计算器/日历/闹钟等 |
| 手势 | 单击/双击/长按/三击，可配置 |
| 显示设置 | 球大小/透明度、面板透明度、智能定位、智能隐藏、锁屏显示 |
| 主题 | 主题商店、在线下载、DIY 主题编辑器 |
| 其他 | 网页搜索栏、通知栏小部件、应用推荐/广告、评分弹窗、更新检查 |

## 重制版取舍

保留并重做：悬浮球 + 可编辑多页面板 + 系统动作 + 音量/亮度 + 手电筒 + 应用抽屉/应用快捷方式 + 位置/外观/长按设置。

移除：广告位与广告 SDK、统计、推送、更新、评分、主题商店/DIY 主题、联系人/电话/短信、相机/自拍、内存清理、Root、设备管理器锁屏、网页搜索、通知小部件、插件化与保活组件。

权限收敛为：悬浮窗、前台服务、通知、振动、修改系统设置（仅亮度可选）、无障碍服务。无 INTERNET、无相机、无存储、无联系人、无位置。

## 静态观察的边界

- 未运行原 APK，未在真机/模拟器上观察行为；功能判断来自 manifest、资源、布局与反编译代码。
- 反编译代码有混淆与错误（JADX 报告 3 个错误），不能保证覆盖所有运行时分支。
- 原应用的广告/统计/推送行为可能依赖服务端与初始化路径；本重制版不包含这些组件。
- 反编译产物、截图证据与原 APK 仅保留在本地分析目录，不随仓库分发；原 APK 未被修改。
