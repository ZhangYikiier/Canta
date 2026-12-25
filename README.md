<div align="center">

# CantaNeo

<a href="https://github.com/ZhangYikiier/CantaNeo/releases"><img src="https://raw.githubusercontent.com/ZhangYikiier/CantaNeo/master/composeApp/src/commonMain/composeResources/drawable/app_icon.png" alt="CantaNeo Icon" width="128" /></a>

**免 Root / Root 卸载、隐藏、停用、暂停任意\* Android 应用**  
独立演化自 [samolego/Canta](https://github.com/samolego/Canta) 的 **Root / Shizuku / Dhizuku 三通道**、**Liquid Glass & Material 3 Expressive 双风格重构**与**全简体中文**版本

[![Latest Release](https://img.shields.io/github/v/release/ZhangYikiier/CantaNeo?include_prereleases&style=for-the-badge&logo=github&label=Release&color=blue)](https://github.com/ZhangYikiier/CantaNeo/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/ZhangYikiier/CantaNeo/total?style=for-the-badge&logo=github&label=Downloads&color=informational)](https://github.com/ZhangYikiier/CantaNeo/releases)
![Android 9.0+](https://img.shields.io/badge/Android-9.0%2B%20(SDK%2028%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white)
[![License: LGPL-3.0](https://img.shields.io/badge/License-LGPL--3.0-green?style=for-the-badge)](LICENSE)

</div>

---

> [!WARNING]
> **免责声明**：请自行承担使用风险。误卸载或隐藏关键系统组件可能导致系统异常、无法开机（通常需恢复出厂设置解决）。操作前请仔细阅读应用内的风险徽章说明，建议优先对标记为「推荐移除」的应用进行操作。

## 核心特性（相比原版增强）

- **独立包名共存**：包名改为 `io.github.yikiier.canta`，可与原版 `io.github.samolego.canta` 同时安装使用。
- **Root / Shizuku / Dhizuku 三通道独立开关**：
  - 三个权限通道（**Root 模式 / Shizuku 模式 / Dhizuku 模式**）均提供独立的 Protobuf 持久化开关，并通过全局响应式 `PrivilegeSnapshot` 缓存实时同步状态：打开设置页、操作弹窗或授权引导时首帧即显示最新状态（零闪跳），从权限弹窗、分屏或控制中心返回时自动刷新。
  - **Root 模式（Magisk / KernelSU / APatch）**：多路径自动探测并缓存可用 `su` 二进制（含 `/data/adb/ksu/bin/su`、`/data/adb/ap/bin/su` 直接 `execve` 兜底），开启后可执行卸载、重装、隐藏、停用与暂停全部操作。
  - **Shizuku / Dhizuku 通道**：实时检测 Binder 状态并兼容 Stellar 等分支；默认以 Shizuku 为主通道，受限时自动回退至 Dhizuku (Device Owner) 兜底加强，也支持关闭 Shizuku 纯 Dhizuku 独立运行。
  - **授权引导弹窗优化**：顶部内置「前往设置 → 权限与通道」提示与快捷按钮，固定标题与底部操作栏防止长列表裁切，并支持在应用内直接完成各通道开启。
- **多模式应用控制（按干净程度排序）**：
  - 底部悬浮胶囊导航栏（**已安装 / 已受控 / 已卸载**，适配 Liquid Glass 液态玻璃折射球与 Material 3 Expressive 弹簧指示胶囊），支持点击与按住拖动切换（含触觉反馈），各标签页独立保留滚动进度；「已受控」页按干净程度（**已隐藏 → 已停用 → 已暂停**）排序集中管理。
  - 支持单应用操作与多选批量一键冻结 / 解冻，执行期间显示悬浮进度胶囊并防止重复点击；操作未完成时展示各应用失败原因并提供「查看日志」快捷入口。
  - **安全防误触保护**：卸载与重装已卸载应用始终提供二次确认；拦截对 CantaNeo、Shizuku、Dhizuku 自身的破坏性操作。

| 顺序 | 模式 | 干净程度 | 所需通道 | 说明 |
| :---: | :---: | :---: | :---: | :--- |
| 1 | **卸载** | 最彻底 | Root / Shizuku / Dhizuku（自动兜底） | 从当前用户移除应用，可在「已卸载」列表恢复安装 |
| 2 | **隐藏** | 较彻底 | Root / Dhizuku | 对系统及桌面完全不可见，可在「已受控」列表恢复 |
| 3 | **停用** | 中等 | Root / Shizuku | 将应用设为停用状态，阻止自启与后台运行 |
| 4 | **暂停** | 轻量 | Root / Dhizuku 优先 / Shizuku 备用 | 挂起应用与通知，图标置灰，不移除数据 |
| — | **一键冻结 / 解冻** | 快捷批量 | 自动择优通道 | 自动按可用通道批量冻结（优先隐藏/停用，兜底暂停）或恢复 |

- **多模式预设与差异自动检测**：
  - 完整记录 **卸载 / 隐藏 / 停用 / 暂停** 四种目标模式（兼容旧版预设 JSON 导入导出）。
  - 「预设概览」支持按名称 / 包名 / 模式搜索、多选移除（二次确认）以及点击模式标签直接切换单应用目标模式；「添加应用」采用全量同步模式并实时显示「共选 / 新增 / 删除」数量统计。
  - 应用预设时自动对比当前设备状态，列出全部差异项（含 `当前状态 → 目标状态` 转换与权限通道提示），确认后一键同步执行。
- **遥测组件清理与整机隐藏包探测（设置 → 遥测组件）**：
  - 设置页提供独立分组「遥测组件」，内置参考 [Eynnzerr/TelemetryCleaner](https://github.com/Eynnzerr/TelemetryCleaner)（MIT）的 **9 大厂商家族共 19 个运营商注册与遥测组件**（跨厂商、OPPO / 一加 / realme、小米 / Redmi / POCO、vivo / iQOO、华为、荣耀、魅族 / Flyme、摩托罗拉 / 联想、努比亚 / 红魔），自动识别当前设备品牌并优先匹配对应分组。
  - **突破常规列表屏蔽**：在 Root / Shizuku 通道下通过单次高速 `dumpsys package p` 流式探测（带 15 秒硬超时断管保护），不仅能检出被厂商隐藏的遥测组件（如 ColorOS 的 `com.coloros.regservice`），还会同步发现**整机所有不在常规 `getInstalledPackages` / `pm list packages -u` 中的隐藏系统应用**；自动过滤 `pkg=null` 且未安装的残留空壳记录，并兼容 `UPDATED_SYSTEM_APP` 标志与隐藏系统包的卸载 / 停用 / 恢复 / 状态回读。
  - 清理遥测组件**不受「允许选择“危险勿删”项」开关限制**；受系统保护的组件（如 `com.oplus.olc`、`com.vivo.devicereg`）支持提示尝试 **Dhizuku、Root 或隐藏/停用**；支持点击展开查看详细隐私行为说明、「查看应用信息」、全选运行中、重新扫描以及批量操作，深度适配双风格与横屏双栏对齐布局。
- **双界面风格与主题切换（Liquid Glass & Material 3 Expressive）**：
  - 设置 (Settings) 页新增 **界面风格** 切换，支持在 **Liquid Glass（液态玻璃）** 与 **Material 3 Expressive** 两套完整视觉体系间实时切换并 Protobuf 持久化，设置页本身同步完成双风格重塑：
    - **Liquid Glass**：全面切换为纯无彩色 iOS 26 / SaltUI 规范配色与 SaltUI 标准玻璃参数（`SaltGlassDefaults`）；修复 HWUI 硬件圆角阴影方框伪影；基于 `io.github.kyant0:backdrop`，提供悬浮顶栏、可按住拖动的 iOS 风格底部/竖向导航栏与清透光学折射放大玻璃球（修复左右拖动位移不对称、拖动实时还原原标签图标着色，支持果冻形变与彩虹色散棱边）；预测性返回手势仅作用于弹窗自身而保持背景静止；新增光学 **`LiquidToggle` 开关**（按住/拖动 `1.5×` 缩放并切换为色散折射玻璃透镜，静止态零离屏模糊）、**液态玻璃下拉刷新水滴指示器**（带过拉拉伸形变与阈值触觉反馈）以及共享 **`SegmentedPillSwitcher` 分段滑块**（丝滑纯白悬浮胶囊，支持点击/横向拖动与触觉反馈）。
    - **Material 3 Expressive**：采用大胆排版层级、高饱和活力配色容器、有机圆角形变（按下/选中平滑变圆角）、连接式按钮组（Connected Button Group）、弹簧滑动指示胶囊（含拖动触觉反馈）、清爽无拖动的原生弹出菜单以及零 Backdrop 离屏分配的高刷性能体验。
  - 原明暗模式更名为 **主题选择**：支持 **跟随系统 / 亮色模式 / 暗色模式**，切换即时生效并动态反色状态栏与导航栏图标。
  - **关于 / 开源软件声明 / 赞助页面**：设置页新增「关于」入口，提供应用图标、名称、版本与项目地址，并内置「开源软件声明」（含 LGPL-3.0 协议与第三方开源组件列表）和「赞助」（微信 / 支付宝二维切换、长按保存到相册）两个二级页面，全面适配双风格与横屏双栏等高对齐布局。
  - **横屏与挖孔摄像头全面适配**：全应用顶栏、列表、侧栏、悬浮按钮、锚定菜单与弹窗统一适配横向安全区（`WindowInsets.safeDrawing`），90° 与 270° 横屏下自动避让摄像头挖孔，背景与渐变模糊保持全屏无黑边沉浸；横屏主界面重构为左侧悬浮竖向液态玻璃导航栏（`LiquidVerticalNavRail`，支持按住上下拖动与果冻放大折射）、顶部内联搜索栏与 `2` 图标操作胶囊，大横屏（≥ `720.dp`）点击应用时右侧平滑展开分栏详情检查器（Master-Detail `AppInspectorPane`）；设置、关于、开源软件声明、赞助、遥测组件清理、预设与日志页均自动切换为双列/自适应网格布局，筛选菜单与各弹窗均采用紧凑横屏网格与 160dp 阻尼过冲容错。
  - **更跟手连贯的交互细节**：弹出菜单（更多 / 筛选 / 预设 / 设置）移植 [Costben/coui17](https://github.com/Costben/coui17) 的三波独立弹簧与贝塞尔重力弧开合动画，搭配共享单遮罩标量弹簧拖动高亮（保留 retarget 速度与快点最小可见度），同时支持 `surfaceAlpha` 无伪影动画与同步零延迟 2D 弹性拖动；修复弹窗、对话框与搜索栏预测性返回手势提交时回弹至 100% 再收缩的闪烁问题，取消返回手势平滑回弹。搜索框（主界面与预设概览弹窗）均支持自动拉起输入法、有界弹性拖动与双向预测性返回；预设「添加应用」模式同步支持侧滑预测性返回预览；一屏能完整显示的弹窗自动禁用多余拖动；导航栏、顶栏操作胶囊、开关与分段滑块均提供细腻震动反馈。
  - **渐进模糊按需分布**：主界面与列表弹窗（预设概览 / 差异检测）按滚动状态按需开启顶部与底部 `ProgressiveEdgeBlur`，设置 / 日志 / 预设 / 开源声明 / 遥测组件清理等二级页保留顶部渐进模糊（双栏页面同步监听左右两栏滚动状态）；「特殊标志」弹窗移除多余模糊，全部条目一屏清晰展示。
  - 参考 `Moriafly/SaltUI` 的圆角分组设置卡片与 Tonal 风险徽章；应用详情弹窗优化包名胶囊复制反馈与已卸载应用关闭按钮；日志页支持 `LocalLiquidBackdrop` 作用域、圆角裁剪水波纹、Tonal 明暗语义色、稳定 `key` 与空状态提示；支持双击左上角「CantaNeo」平滑回顶、全局状态栏与导航栏全沉浸，以及多页面预测性返回圆角卡片动画。
- **性能、内存与安装包体积优化**：
  - **按需懒加载 + 有界 LRU 图标缓存**：Android 端图标分辨率封顶 `128px`，取消冷启动全量预解码与 `ApplicationInfo` 强引用驻留，改为可见项按需加载 + 上限 100 张 LRU 缓存，`onTrimMemory` 退后台自动回收图标与 UAD 内存缓存；预设概览与差异弹窗同步接入按需懒加载（真机 543 应用实测：Bitmap 内存 **56.4 MB → 1.2 MB**，Native Heap **110.7 MB → 57.9 MB**，总 PSS **151.1 MB → 107.3 MB**）。
  - **单次高速扫描 & 轻量缓存**：Root / Shizuku 扫描合并为单次 `dumpsys package p` 流式读取（实测应用列表冷启动加载耗时 **1,640 ms → 168 ms**）；`AppInfo` 预缓存小写排序/搜索键；UAD 标注列表仅落盘 `description` 与 `removal` 精简字段并补上 `@Volatile`；`FileAppStorage` 增加 `AtomicMoveNotSupportedException` 兜底与失败清理临时文件。
  - **轻量网络栈 & APK 瘦身**：Android / Desktop 移除重型 `Ktor + OkHttp` 网络栈改用标准库 `HttpURLConnection`（支持 gzip 与超时）；配置 `localeFilters`（`en`, `zh-rCN`）、`abiFilters`（`arm64-v8a`, `armeabi-v7a`），排除冗余元数据与 `kotlin_builtins`，移除传统 `ic_launcher.png` 并优化赞助二维码 JPG，Release APK 从 **4.96 MB（`5,196,013 B`）降至 4.21 MB（`4,410,480 B`，-15.1%）**。
  - `LiquidGlassSwitch` 仅在按住/拖动过渡时计算 `blur`/`lens`，静止态零离屏模糊开销；**Material 3 Expressive** 模式下跳过全部 `rememberLayerBackdrop` 离屏图层分配。
  - `AppTile` 仅在 M3E 下启用圆角形变动画并复用静态圆角形状，`AppBadge` 静态复用 `BADGE_SHAPE` 并按 `(color, isDark)` 缓存配色；`PrivilegeSnapshot` 后台串行预热消除设置页闪烁；修复冷启动双加载转圈并消除 `MainScreen` 组合期状态写入。
  - 风险徽章引入内存缓存、5 分钟会话冷却、8 秒超时与后台解析，列表与徽章更新合并为单次快照写入。
  - `LiquidInteractiveHighlight` 延迟编译 AGSL `RuntimeShader`，并将 `gestureModifier` 统一置于 `graphicsLayer` 之前以消除坐标反馈震荡；`AppListViewModel` 单趟过滤并短路空搜索词，批量勾选/取消改用单次快照 `removeAll`；复用全局 `CAPSULE_SHAPE`、`Dropdown` 缓存 `BorderStroke`；`CantaApp` 消除切换标签页时的 `NavHost` 重组并跳过静止页多余裁切阴影；`LogUtils` 改为跨平台无锁 `StateFlow` 快照（上限 500 条并预格式化时间戳）。
  - 全应用 `ProgressiveEdgeBlur` 统一使用 `derivedStateOf` 监听滚动状态（`canScrollBackward` / `canScrollForward`），静止或短列表时跳过离屏模糊 Pass，降低 GPU 功耗并提升帧时间稳定性；各标签页共享托管滚动状态并常驻保活，跨标签或往返设置/预设/日志页均完整保留滚动进度。
- **全简体中文与隐私精简**：
  - 仅保留简体中文资源，完整汉化风险徽章、筛选菜单、权限引导及应用内日志。
  - 操作成功弹窗精简为单个「确认」按钮，移除捐赠提示弹窗。
  - **零遥测**：不包含任何第三方统计、广告或上报 SDK。
  - **会话级日志**：保留应用内日志查看功能便于排障，划掉后台或退出应用后自动清空本次日志。

## 使用指南

### 系统要求

- **Android 9.0 及以上（SDK 28+）**
- 无需 Root 权限（已 Root 设备亦可选用内置 Root 模式）

### 激活权限通道（三选一或组合启用）

1. **Root 模式（已 Root 设备可选）**
   - 兼容 Magisk、KernelSU（含 KernelSU Next / SukiSU）、APatch 等提供标准 `su` 的管理器。
   - 在本应用「设置 (Settings) → 权限与通道」开启「Root 模式」即可（KernelSU / APatch 需先在管理器超级用户列表中为 CantaNeo 授权）。
2. **Shizuku（免 Root 推荐基础通道）**
   - 安装并激活 [Shizuku](https://github.com/RikkaApps/Shizuku)（参考 [官方激活指南](https://shizuku.rikka.app/guide/setup/)）。
   - **Android 16+** 设备可使用适配分支：[roro2239/Stellar](https://github.com/roro2239/Stellar)。
   - 可在「设置 (Settings) → 权限与通道」独立开关「Shizuku 模式」。
3. **Dhizuku（免 Root 权限加强 / 独立运行通道）**
   - 安装并按说明激活 [Dhizuku](https://github.com/iamr0s/Dhizuku) 的 Device Owner 权限。
   - 在本应用「设置 (Settings) → 权限与通道」开启「Dhizuku 模式」并确认状态为已激活。
4. **开始使用**：打开 CantaNeo，在「设置 (Settings) → 权限与通道」确认对应通道开关已开启并完成授权，选择目标应用并执行卸载 / 隐藏 / 停用 / 暂停操作即可。

> \* **兼容性提示**：部分厂商定制系统（如 ColorOS 等）对个别核心系统包施加了额外策略保护，可能会拒绝隐藏或卸载请求。遇到此类应用时，可尝试切换权限通道或改用「暂停」模式。

## 版本命名规范

- CantaNeo 自 **10.0** 起采用**独立递增版本号**（`10.0` → `10.1` → `10.2` ……），应用内版本号（系统「应用详情」与「设置 (Settings)」页）、GitHub [发行版 (Releases)](https://github.com/ZhangYikiier/CantaNeo/releases) 标签（如 `v10.0`）以及安装包文件名（如 `cantaneo-v10.0-release.apk`）保持一致；仅在需要预发布测试包时额外附加后缀。
- 每次发布都会持续递增 `versionCode`，确保旧版本可直接覆盖升级，无需卸载重装。

## 安装包校验

为确保下载的 APK 未被篡改，可核对签名证书指纹或文件哈希：

**正式版签名证书 SHA-256 指纹：**
```text
B9:01:3D:EA:F1:95:A3:C0:B3:0F:AF:E3:CF:D1:60:36:B2:DD:D2:81:F8:84:76:AD:A5:AA:5F:67:B8:7C:3A:ED
```

**文件完整性校验（使用发行版附带的 `SHA256SUMS.txt`）：**
```bash
# Linux / macOS
sha256sum -c SHA256SUMS.txt
```
```powershell
# Windows (PowerShell)
Get-FileHash .\cantaneo-v10.6-release.apk -Algorithm SHA256
```

## 构建说明

- 环境要求：JDK 21、Android SDK（编译环境已在 GitHub Actions 配置）。
- 常用命令：
  ```bash
  # 运行单元测试
  ./gradlew :packages:desktopTest :composeApp:desktopTest

  # 构建 Debug / Release APK
  ./gradlew :androidApp:assembleDebug
  ./gradlew :androidApp:assembleRelease
  ```
- **CI 正式版签名 Secrets**：在仓库 `Settings → Secrets and variables → Actions` 中配置以下密钥后，GitHub Actions 会自动签名并输出经 R8 混淆压缩的 Release APK（否则生成未签名包）：
  - `KEYSTORE_FILE_BASE64`
  - `KEYSTORE_KEY_ALIAS`
  - `KEYSTORE_PASSWORD`
  - `KEYSTORE_KEY_PASSWORD`
- **发布工作流**：手动触发 `Build & prepare draft Android release`（`.github/workflows/release.yml`）时，可留空 `release_suffix` 直接发布对应正式版（如 `v10.0`），或在需要预发布包时填入后缀与 `prerelease`。

## 致谢与参考

- [samolego/Canta](https://github.com/samolego/Canta) — 上游原版项目（CantaNeo 独立演化自该项目，遵循 LGPL-3.0 协议）
- [iamr0s/Dhizuku](https://github.com/iamr0s/Dhizuku) & Dhizuku-API — Device Owner 权限共享框架
- [Eynnzerr/TelemetryCleaner](https://github.com/Eynnzerr/TelemetryCleaner) — 遥测组件清理清单、Dhizuku 权限与 `dumpsys` 隐藏包探测参考（MIT）
- [Universal-Debloater-Alliance/universal-android-debloater-next-generation](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation) — 应用精简与风险说明列表
- [RikkaApps/Shizuku](https://github.com/RikkaApps/Shizuku) — 免 Root 系统 API 调用框架
- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) — 实时液态玻璃折射与物理动效参考
- [Moriafly/SaltUI](https://github.com/Moriafly/SaltUI) — 圆角分组卡片与极简视觉美学参考
