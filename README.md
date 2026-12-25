<div align="center">

# CantaNeo

[![CantaNeo Icon](https://raw.githubusercontent.com/ZhangYikiier/CantaNeo/master/androidApp/src/main/res/mipmap-xxxhdpi/ic_launcher.png)](https://github.com/ZhangYikiier/CantaNeo/releases)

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
- **双界面风格与主题切换（Liquid Glass & Material 3 Expressive）**：
  - 设置 (Settings) 页新增 **界面风格** 切换，支持在 **Liquid Glass（液态玻璃）** 与 **Material 3 Expressive** 两套完整视觉体系间实时切换并 Protobuf 持久化，设置页本身同步完成双风格重塑：
    - **Liquid Glass**：基于 `io.github.kyant0:backdrop`，提供悬浮顶栏、可按住拖动的 iOS 风格底部/竖向导航栏与清透光学折射放大玻璃球（支持果冻形变与彩虹色散棱边）；新增光学 **`LiquidToggle` 开关**（按住/拖动 `1.5×` 缩放并切换为色散折射玻璃透镜，静止态零离屏模糊）与 **液态玻璃下拉刷新水滴指示器**（带过拉拉伸形变与阈值触觉反馈）。
    - **Material 3 Expressive**：采用大胆排版层级、高饱和活力配色容器、有机圆角形变（按下/选中平滑变圆角）、连接式按钮组（Connected Button Group）、弹簧滑动指示胶囊（含拖动触觉反馈）、清爽无拖动的原生弹出菜单以及零 Backdrop 离屏分配的高刷性能体验。
  - 原明暗模式更名为 **主题选择**：支持 **跟随系统 / 亮色模式 / 暗色模式**，切换即时生效并动态反色状态栏与导航栏图标。
  - **横屏与挖孔摄像头全面适配**：全应用顶栏、列表、侧栏、悬浮按钮、锚定菜单与弹窗统一适配横向安全区（`WindowInsets.safeDrawing`），90° 与 270° 横屏下自动避让摄像头挖孔，背景与渐变模糊保持全屏无黑边沉浸；横屏主界面重构为左侧悬浮竖向液态玻璃导航栏（`LiquidVerticalNavRail`，支持按住上下拖动与果冻放大折射）、顶部内联搜索栏与 `2` 图标操作胶囊，大横屏（≥ `720.dp`）点击应用时右侧平滑展开分栏详情检查器（Master-Detail `AppInspectorPane`）；设置、预设与日志页自动切换为双列/自适应网格布局，筛选菜单与各弹窗均采用紧凑横屏网格与 160dp 阻尼过冲容错。
  - **更跟手连贯的交互细节**：弹出菜单（更多 / 筛选 / 预设 / 设置）移植 [Costben/coui17](https://github.com/Costben/coui17) 的三波独立弹簧与贝塞尔重力弧开合动画，搭配共享单遮罩标量弹簧拖动高亮（保留 retarget 速度与快点最小可见度），同时支持 `surfaceAlpha` 无伪影动画与同步零延迟 2D 弹性拖动；修复弹窗、对话框与搜索栏预测性返回手势提交时回弹至 100% 再收缩的闪烁问题，取消返回手势平滑回弹。搜索框（主界面与预设概览弹窗）均支持自动拉起输入法、有界弹性拖动与双向预测性返回；预设「添加应用」模式同步支持侧滑预测性返回预览；一屏能完整显示的弹窗自动禁用多余拖动；卡片与弹窗内按钮限制位移上限防止被圆角裁切。
  - **渐进模糊按需分布**：主界面与列表弹窗（预设概览 / 差异检测）按滚动状态按需开启顶部与底部 `ProgressiveEdgeBlur`，设置 / 日志 / 预设主页面仅保留顶部渐进模糊；「特殊标志」弹窗移除多余模糊，全部条目一屏清晰展示。
  - 参考 `Moriafly/SaltUI` 的圆角分组设置卡片与 Tonal 风险徽章；应用详情弹窗优化包名胶囊复制反馈与已卸载应用关闭按钮；日志页支持 Tonal 明暗语义色、稳定 `key` 与空状态提示；支持双击左上角「CantaNeo」平滑回顶、全局状态栏与导航栏全沉浸，以及多页面预测性返回圆角卡片动画。
- **性能与高刷优化**：
  - `LiquidGlassSwitch` 仅在按住/拖动过渡时计算 `blur`/`lens`，静止态零离屏模糊开销；**Material 3 Expressive** 模式下跳过全部 `rememberLayerBackdrop` 离屏图层分配。
  - `AppTile` 仅在 M3E 下启用圆角形变动画并复用静态圆角形状，`AppBadge` 静态复用 `BADGE_SHAPE` 并按 `(color, isDark)` 缓存配色；`PrivilegeSnapshot` 后台串行预热消除设置页闪烁；修复冷启动双加载转圈并消除 `MainScreen` 组合期状态写入。
  - 独立 `mutableStateMapOf` 图标缓存并由叶子 `AppIconImage` 按需读取，下拉刷新跳过已缓存及已尝试包名，流式图标到达零过滤、零重排；风险徽章引入内存缓存、5 分钟会话冷却、8 秒超时与后台解析，列表与徽章更新合并为单次快照写入。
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
Get-FileHash .\cantaneo-v10.5-release.apk -Algorithm SHA256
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
- [Eynnzerr/TelemetryCleaner](https://github.com/Eynnzerr/TelemetryCleaner) — Dhizuku 权限调用参考
- [303562915/unicanta](https://github.com/303562915/unicanta) — Canta 结合 Dhizuku 增强思路参考
- [Universal-Debloater-Alliance/universal-android-debloater-next-generation](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation) — 应用精简与风险说明列表
- [RikkaApps/Shizuku](https://github.com/RikkaApps/Shizuku) — 免 Root 系统 API 调用框架
- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) — 实时液态玻璃折射与物理动效参考
- [Moriafly/SaltUI](https://github.com/Moriafly/SaltUI) — 圆角分组卡片与极简视觉美学参考
