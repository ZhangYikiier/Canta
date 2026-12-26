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
> **免责声明**：请自行承担使用风险。误卸载或隐藏关键系统组件可能导致系统异常、无法开机（通常需恢复出厂设置解决）。操作前请仔细阅读应用内的风险徽章与「关于 → 免责声明」说明，建议优先对标记为「推荐移除」的应用进行操作。

## 核心特性

- **独立包名共存**：包名改为 `io.github.yikiier.canta`，可与原版 `io.github.samolego.canta` 同时安装使用。
- **Root / Shizuku / Dhizuku 三通道独立开关**：
  - 三个权限通道均提供独立的持久化开关，并通过全局响应式状态缓存实时同步：打开设置页、操作弹窗或授权引导时首帧即显示最新状态（零闪跳），从权限弹窗或系统界面返回后自动刷新。
  - **Root 模式（Magisk / KernelSU / APatch）**：多路径自动探测可用 `su` 二进制（含 KernelSU / APatch 直接路径兜底），开启后可执行卸载、重装、隐藏、停用与暂停全部操作。
  - **Shizuku / Dhizuku 通道**：实时检测 Binder 状态并兼容 Stellar 等分支；默认以 Shizuku 为主通道，受限时自动回退至 Dhizuku（Device Owner）兜底加强，也支持关闭 Shizuku 纯 Dhizuku 独立运行。
  - **授权引导优化**：顶部内置「前往设置 → 权限与通道」提示与快捷按钮，固定标题与底部操作栏防止长列表裁切，并支持在应用内直接开启各通道。
- **多模式应用控制与安全保护**：
  - 底部悬浮胶囊导航栏（**已安装 / 已受控 / 已卸载**），支持点击与按住拖动切换（含触觉反馈），各标签页独立保留滚动进度；三大列表与预设概览统一按 **拼音 + 英文字母顺序** 排序（`0` → `A–Z` 中英文混排 → `#`），并在右侧配备自适应 **快速拖动字母索引栏**（竖屏完整 `0 / A–Z / #`，横屏紧凑点状导轨，拖动时弹出双风格跟手字母预览气泡与触觉反馈，支持 Liquid Glass 折射与 Material 3 Expressive 容器样式，省电模式自动零模糊降级）。
  - 支持首次启动自动请求国产 ROM 运行时「读取应用列表」权限（`GET_INSTALLED_APPS`），授权或从系统设置返回后自动重载；空列表态「未找到应用」支持双风格下拉刷新与引导提示。
  - 支持单应用操作与多选批量一键冻结 / 解冻，执行期间显示悬浮进度胶囊并防止重复点击；操作未完成时展示失败原因并提供「查看日志」入口。
  - 卸载与重装均提供二次确认，并拦截对 CantaNeo、Shizuku、Dhizuku 自身的破坏性操作。

| 顺序 | 模式 | 干净程度 | 所需通道 | 说明 |
| :---: | :---: | :---: | :---: | :--- |
| 1 | **卸载** | 最彻底 | Root / Shizuku / Dhizuku（自动兜底） | 从当前用户移除应用，可在「已卸载」列表恢复安装 |
| 2 | **隐藏** | 较彻底 | Root / Dhizuku | 对系统及桌面完全不可见，可在「已受控」列表恢复 |
| 3 | **停用** | 中等 | Root / Shizuku | 将应用设为停用状态，阻止自启与后台运行 |
| 4 | **暂停** | 轻量 | Root / Dhizuku 优先 / Shizuku 备用 | 挂起应用与通知，图标置灰，不移除数据 |
| — | **一键冻结 / 解冻** | 快捷批量 | 自动择优通道 | 自动按可用通道批量冻结（优先隐藏 / 停用，兜底暂停）或恢复 |

- **多模式预设与差异检测**：
  - 完整记录 **卸载 / 隐藏 / 停用 / 暂停** 四种目标模式，兼容旧版预设 JSON 导入导出。
  - 「预设概览」支持按名称 / 包名 / 模式搜索、多选移除（二次确认）以及点击模式标签直接切换目标模式；「添加应用」采用全量同步模式并实时显示「共选 / 新增 / 删除」统计。
  - 应用预设时自动对比当前设备状态，列出全部差异项与通道提示，确认后一键同步执行。
- **遥测组件与整机隐藏包探测（设置 → 遥测组件）**：
  - 设置页提供独立「遥测组件」分组，内置参考 [Eynnzerr/TelemetryCleaner](https://github.com/Eynnzerr/TelemetryCleaner)（MIT）的 **9 大厂商家族共 19 个运营商注册与遥测组件**（跨厂商、OPPO / 一加 / realme、小米 / Redmi / POCO、vivo / iQOO、华为、荣耀、魅族 / Flyme、摩托罗拉 / 联想、努比亚 / 红魔），自动识别当前设备品牌并优先匹配对应分组。
  - **突破常规列表屏蔽**：在 Root / Shizuku 通道下通过单次高速 `dumpsys package p` 流式探测（带 15 秒硬超时断管保护），可检出被厂商隐藏的遥测组件（如 ColorOS 的 `com.coloros.regservice`）以及整机不在常规列表中的隐藏系统应用，自动过滤无效残留空壳记录，并兼容隐藏系统包的卸载 / 停用 / 重装 / 状态回读与一键解冻。
  - 清理遥测组件**不受「允许选择“危险勿删”项」开关限制**；受系统保护的组件（如 `com.oplus.olc`、`com.vivo.devicereg`）支持提示尝试 **Dhizuku、Root 或隐藏/停用**；概览卡片底部统一提供等宽双风格「全选运行中 / 清空勾选」按钮，竖屏支持双风格下拉刷新与右下角悬浮「操作 / 重装」胶囊（与主界面样式、配色与图标统一），横屏右上角提供与返回键等高的「操作 / 重装」胶囊及点击整圈旋转刷新按钮；多选状态下支持预测性返回手势实时缩放悬浮胶囊并清空勾选；操作未完成弹窗支持一键「查看日志」。
- **关于 / 免责声明 / 开源声明 / 支持赞助**：
  - 设置页「关于」入口展示应用图标、名称与版本信息，并提供「项目地址」「免责声明」（与首次启动弹窗统一五大结构化板块与底部醒目红色确认提示，启动弹窗需滑到底部触发轻震动并完成 5 秒倒计时后方可点击「继续」）「开源声明」（LGPL-3.0 协议与第三方开源致谢）及「支持赞助」（微信 / 支付宝切换、二维码长按保存到相册），完整适配双界面风格与横屏等高双栏布局。
- **全简体中文与零遥测**：
  - 仅保留简体中文资源，完整汉化风险徽章、筛选菜单、权限引导及应用内日志。
  - 不包含任何第三方统计、广告或上报 SDK；应用内日志仅保留当前会话（划掉后台或退出即清空）。

## 双界面风格与交互体验

在「设置 (Settings) → 外观与交互」中可实时切换 **界面风格**、**主题选择（跟随系统 / 亮色模式 / 暗色模式）** 以及 **预测性返回** 开关（关闭后所有页面、弹窗与菜单改为即时返回）：

- **Liquid Glass（液态玻璃）**：
  - 采用纯无彩色 iOS 26 / SaltUI 规范配色与标准玻璃模糊参数，修复圆角阴影伪影；提供悬浮顶栏、可按住拖动的底部 / 竖向液态玻璃导航栏与光学折射放大玻璃球（左右对称位移、实时还原原标签图标着色、果冻形变与色散棱边）。
  - 配套光学开关（按住/拖动 `1.5×` 缩放折射，静止态零离屏模糊）、液态玻璃下拉刷新水滴指示器与丝滑分段滑块；按压跟手聚光柔光支持有界半径与平滑衰减，避免整卡泛白；预测性返回手势仅作用于弹窗自身而保持背景静止。
- **Material 3 Expressive**：
  - 大胆排版层级、活力配色容器、有机圆角形变、连接式按钮组、弹簧滑动指示胶囊以及零离屏模糊的高刷性能体验。
- **全应用卡片与弹窗双风格统一**：
  - 日志页双风格差异化设计：Liquid Glass 采用极简纯中性圆角卡（`18.dp`）+ 半透明语义级别胶囊 + 展开细分隔线；Material 3 Expressive 采用有机圆角形变（`26.dp ↔ 18.dp ↔ 14.dp`）+ 展开色调容器切换 + 实心高对比图标级别胶囊 + 胶囊时间戳与内嵌圆角正文块。
  - 操作选择、特殊标志（竖屏单栏与横屏双栏统一圆角卡片样式）、授权引导提示条、应用详情包名胶囊、导入预设弹窗分段切换器、预设空状态/概览与差异检测条目及已选应用折叠卡均已全面适配 Liquid Glass（纯无彩色 iOS 26 灰白）与 Material 3 Expressive（活力容器与按压有机圆角形变，包含首页左上角标题胶囊按压形变）；全应用菜单、设置、徽章与操作统一配备语义化独立图标（零跨功能重复）。
- **横屏与挖孔摄像头适配**：
  - 全应用统一适配横向安全区（`safeDrawing`），横屏 90° / 270° 下自动避让挖孔摄像头，背景与渐进模糊全屏沉浸无黑边。
  - 横屏主界面重构为左侧悬浮竖向导航栏、顶部内联搜索栏与双图标操作胶囊；大横屏（≥ `720.dp`）支持右侧平滑展开分栏详情检查器（整栏统一滚动释放阅读空间、配备可拖动液态玻璃关闭按钮与双风格渐近模糊；分栏开启时覆盖其上的筛选/更多菜单与弹窗通过合并 Backdrop 保持完整液态玻璃折射）；设置、关于、开源声明、支持赞助、遥测组件清理、预设与日志页均自动切换为双栏或自适应网格布局（双栏等高对齐、滚动状态同步触发顶部渐进模糊）。
- **跟手连贯的动效细节**：
  - 弹出菜单参考 [Costben/coui17](https://github.com/Costben/coui17) 的三波独立弹簧与贝塞尔重力弧开合动画，搭配共享单遮罩拖动高亮与有界 2D 弹性拖动；「界面风格」菜单优化宽度使 `Material 3 Expressive` 选中态单行完整展示。
  - 修复横屏关闭详情栏时的负数 padding 闪退与弹窗/搜索栏预测性返回提交时的闪烁问题；搜索框支持自动拉起输入法、按住拖动与双向预测性返回；一屏可完整展示的弹窗自动禁用多余拖动；双击左上角「CantaNeo」平滑回顶；关键交互均配备细腻触觉反馈。
  - 全应用可滚动弹窗（操作选择、免责声明、特殊标志、预设编辑/导入、差异检测、预设概览、授权引导等）统一支持无色差双风格渐近模糊（同步支持 Material 3 Expressive 材质渐近模糊，短弹窗零离屏开销）；渐进模糊按滚动状态按需开启，静止或短列表时跳过离屏模糊渲染。

## 性能与体积优化

在真机（543 个应用、560 dpi）上的典型实测对比：

| 指标 | 优化前 | 优化后 | 变化 |
| :--- | :---: | :---: | :---: |
| Bitmap 内存 | 56.4 MB | 1.2 MB | **-97.8%** |
| Java Heap（PSS） | 34.8 MB | 8.8 MB | **-74.8%** |
| Native Heap | 110.7 MB | 57.9 MB | **-47.7%** |
| 总 PSS 内存 | 151.1 MB | 107.3 MB | **-29.0%** |
| 应用列表冷启动加载 | 1,640 ms | 168 ms | **-89.8%** |
| Release APK 体积 | 4.96 MB | 约 4.18 MB | **约 -15.7%** |

> 后台切入并触发内存修剪后，实测常驻 `Java Heap` 约 **2.1 MB**、`Native Heap` 约 **33.8 MB**、`Graphics` **0 MB**、总 `PSS` 约 **83.3 MB**。

- **图标与内存**：可见项按需懒加载 + `128px` 分辨率封顶 + 100 张 LRU 缓存，后台内存紧张时自动释放图标、缺失探测集与标注缓存；风险徽章加载完成后自动裁剪未命中本机的 UAD 全量条目；应用列表与风险徽章合并单次快照写入，降低重组与 GC 压力。
- **扫描与存储**：Root / Shizuku 扫描合并为单次 `dumpsys package p` 流式读取；UAD 标注列表改用精简 DTO 单趟反序列化与直接序列化落盘（自动剔除空条目，彻底跳过完整 JSON DOM 树以压低解析与缓存期堆峰值），缓存启用透明 GZIP 压缩（兼容旧明文）与原子写入降级兜底；`ProtoBlobStore` 在设置或预设无实际变更时跳过编码与磁盘写入；预设导入复用已扫描清单（含厂商隐藏包）并在必要时批量探测。
- **网络栈与瘦身**：Android / Desktop 改用标准库 `HttpURLConnection`（支持 gzip 与超时）；移除重型 `materialIconsExtended` 替换为按需内联官方矢量图标；仅保留单一权威简体中文资源文件 `values/strings.xml` 并清理冗余未引用词条；`localeFilters` 仅保留 `zh-rCN` 并启用 `abiFilters`，启动图标转为无损 WebP，排除冗余元数据与 `kotlin_builtins`，并在 Release 包裁剪第三方 `Log.v/d` 调用。
- **渲染、功耗与保活**：基于 `drawWithCache` 缓存渐近模糊边缘淡出画刷（零每帧分配）；短预设弹窗、大横屏短详情栏与短对话框按需跳过离屏 `layerBackdrop` 录制；液态玻璃开关轨道、顶栏三图标胶囊与底部/侧边导航栏玻璃球在静止态跳过离屏层录制与冗余折射；应用退到后台自动解绑 Dhizuku 跨进程 `UserService`；核心设置与预设流改用零常驻协程的 `StateFlow` 映射/组合（`mapState` / `combineState`），避免退后台常驻空转协程并实现首帧同步零闪烁；系统开启省电模式（Battery Saver）时自动降级关闭全部实时模糊、渐近模糊、边缘淡出离屏合成、按压跟手聚光着色器与折射着色器，并跳过多余 `LayerBackdrop` / `CanvasBackdrop` 分配，同时保留弹簧动效及顶栏/底栏拖动跟手蓝色着色；静止态应用、日志与操作选项卡片跳过多余缩放图层变换；遥测清理页仅针对清单 19 个包建立状态映射并实现 `O(1)` 查找；`HorizontalPager` 离屏预加载页数降至 `1`，冷启动已授权时短路跳过读取应用列表权限探测 IPC 与偏好读取，窗口焦点权限探测增加 `1.5s` 节流；核心 ViewModel 提升至进程级 `ViewModelStore`，配合 `singleTop`（规范覆写 `onNewIntent`）、`alwaysRetainTaskState` 与关键 UI 状态保存（搜索、详情包名、日志展开项、预设弹窗/差异目标与遥测展开项均使用 `rememberSaveable`），避免滚动、热重启或极端杀进程重建后丢失进度。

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

- CantaNeo 自 **10.0** 起采用**独立递增版本号**（`10.0` → `10.1` → `10.2` ……），应用内版本号（系统「应用详情」与「设置 (Settings)」页）、GitHub [发行版 (Releases)](https://github.com/ZhangYikiier/CantaNeo/releases) 标签（如 `v10.8`）以及安装包文件名（如 `cantaneo-v10.8-release.apk`）保持一致；仅在需要预发布测试包时额外附加后缀。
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
Get-FileHash .\cantaneo-v10.8-release.apk -Algorithm SHA256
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
- **发布工作流**：手动触发 `Build & prepare draft Android release`（`.github/workflows/release.yml`）时，可留空 `release_suffix` 直接发布对应正式版（如 `v10.8`），或在需要预发布包时填入后缀与 `prerelease`。

## 致谢与参考

- [Canta (Upstream)](https://github.com/samolego/Canta) (`samolego`, `LGPL-3.0`) — 上游原版项目（CantaNeo 独立演化自该项目）
- [Universal Android Debloater NG](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation) (`Universal-Debloater-Alliance`, `GPL-3.0`) — 应用精简与风险说明列表
- [Shizuku & Shizuku API](https://github.com/RikkaApps/Shizuku) (`RikkaApps`, `Apache-2.0`) — 免 Root 系统 API 调用框架
- [Dhizuku & Dhizuku API](https://github.com/iamr0s/Dhizuku) (`iamr0s`, `Apache-2.0`) — Device Owner 权限共享框架
- [TelemetryCleaner](https://github.com/Eynnzerr/TelemetryCleaner) (`Eynnzerr`, `MIT`) — 遥测组件清理清单、Dhizuku 权限与 `dumpsys` 隐藏包探测参考
- [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) (`Kyant0`, `Apache-2.0`) — 实时液态玻璃折射与物理动效参考
- [SaltUI](https://github.com/Moriafly/SaltUI) (`Moriafly`, `Apache-2.0`) — 圆角分组卡片与极简视觉美学参考
- [coui17](https://github.com/Costben/coui17) (`Costben`, `Apache-2.0`) — 弹出菜单三波弹簧开合与拖动高亮动效参考
- [AndroidHiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) (`LSPosed`, `Apache-2.0`) — Android 隐藏 API 访问支持
- [Compose Multiplatform & Jetpack Compose](https://github.com/JetBrains/compose-multiplatform) (`JetBrains / Google`, `Apache-2.0`) — 跨平台声明式 UI 框架
- [Kotlinx Libraries](https://github.com/Kotlin/kotlinx.coroutines) (`JetBrains`, `Apache-2.0`) — 协程、序列化与日期时间库
- [Ktor Client](https://github.com/ktorio/ktor) (`JetBrains`, `Apache-2.0`) — Web 端网络请求客户端
- [dadb](https://github.com/mobile-dev-inc/dadb) (`mobile-dev-inc`, `Apache-2.0`) — 桌面端直连 ADB 协议库
