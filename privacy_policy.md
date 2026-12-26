# CantaNeo 隐私政策

## 简介
本隐私政策说明 CantaNeo（以下简称「本应用」）如何处理相关信息。
CantaNeo 是一款开源免费软件（FOSS）应用管理与精简工具，支持 **Root**、**Shizuku** 与 **Dhizuku** 三种授权通道，帮助用户在本地卸载、隐藏、停用、暂停或恢复应用，以及清理厂商遥测组件。

## 信息收集与使用
CantaNeo **不会**收集、存储、上传或与任何第三方共享您的个人信息。
本应用**不包含**任何统计分析、广告或遥测 SDK。除在用户开启自动更新时可选从 GitHub 拉取公开的 Universal Android Debloater 标记列表（可在「设置 (Settings)」中关闭）外，所有操作均在您的设备本地完成。

## 应用权限说明
CantaNeo 仅在核心功能需要时使用以下权限与能力：

- **Root / Shizuku / Dhizuku 权限通道**：仅在您主动开启并授权后用于执行应用卸载、隐藏、停用、暂停、恢复以及隐藏包 / 遥测组件探测。
- **软件包可见性权限**：
  - `android.permission.QUERY_ALL_PACKAGES`：用于在本地列出已安装、已受控、已卸载的应用及厂商遥测组件。
  - `com.android.permission.GET_INSTALLED_APPS`：在部分国产 ROM 上作为运行时「读取已安装应用列表」权限使用，授权后仅用于在设备本地刷新应用清单。
- **网络访问权限（`android.permission.INTERNET` / `ACCESS_NETWORK_STATE`）**：仅用于在开启「自动更新软件标记列表」时从 GitHub 获取公开的 UAD 应用说明与风险徽章数据；您可在「设置 (Settings)」中随时关闭。
- **保存图片到相册（仅用户主动触发）**：仅在您在「支持赞助」页面长按二维码选择保存时，将内置二维码图片写入设备本地相册（`Pictures/CantaNeo`），不读取您相册中的其他文件。

上述权限仅用于实现应用核心功能，绝不用于任何数据收集或追踪。

## 第三方开源库与公开参考清单
CantaNeo 使用以下第三方库及公开参考清单：

- **Shizuku & Dhizuku**：用于免 Root 调用系统级 API。本应用不会向 Shizuku 或 Dhizuku 开发者传输任何数据。关于 Shizuku 的隐私实践，请参阅 [https://shizuku.rikka.app/](https://shizuku.rikka.app/)。
- **Universal Android Debloater Next Generation**：公开的应用精简说明与风险徽章列表，按需从 GitHub 下载并以 GZIP 压缩形式保存在设备本地。
- **TelemetryCleaner**：公开的厂商运营商注册与遥测组件包名检查清单，完全在设备本地离线比对。

## 本地数据存储
CantaNeo 将设置偏好、预设清单以及可选的 GZIP 压缩标注缓存保存在设备本地。应用内诊断日志仅保留在当前会话内存中，在退出或划掉后台时自动清空。
这些信息**不会离开您的设备**，开发者及任何第三方均无法访问。

## 隐私政策变更
如有需要，我们可能会适时更新本隐私政策。建议您定期查看此页面以了解最新变更内容。

## 联系我们
如果您对本隐私政策有任何疑问或建议，请通过 GitHub 仓库联系我们：[https://github.com/ZhangYikiier/CantaNeo](https://github.com/ZhangYikiier/CantaNeo)。
