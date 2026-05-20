# Android 架构说明

当前 APK 端按 Jetpack/MVVM 方向拆分，不再把主要逻辑集中在 `MainActivity.kt`。

## 分层

- `MainActivity.kt`
  - 只负责 Activity 宿主、沉浸式系统栏、挂载 Compose。
- `DateNoColdViewModel.kt`
  - 管理页面状态、全局 busy、AI 生成、模型校验、Toast 事件。
- `DateNoColdRepository.kt`
  - 封装本地存储和 AI 服务调用，是 UI/ViewModel 访问数据的入口。
- `NetworkMonitor.kt`
  - 封装网络可用性判断。
- `ui/`
  - `DateNoColdApp.kt`：App Shell、底部导航、事件收集。
  - `screens/`：首页、计划、现场、复盘、我的及设置分区。
  - `components/`：通用 Compose 组件和高德地图组件。
  - `theme/`：Material 3 主题、深色模式、Shape/Color 配置。
- `data/`
  - `ai/AiService.kt`：调用 DateNoCold 服务端 `/api/v1/ai/*`，负责模型校验、生成结果解析和客户端前置安全拦截。
  - `map/GaodeMapService.kt`：高德默认城市点位、POI 搜索、安全地点过滤。
- `domain/`
  - `ContentCatalog.kt`：内置话题卡、默认模型等本地领域内容。

## 当前取舍

- 目前依赖注入使用 `ViewModelProvider.Factory` 手动注入，避免为了单 APK 阶段引入 Hilt/Koin 的构建复杂度。
- 官方模型的 API Key 只由服务端管理员配置，Android 不保存也不展示。
- 用户自定义三方模型允许在 Android 端录入 API Key，但目标链路是提交到服务端加密保存，校验和生成仍统一走 `server/` 下的 Java Spring Boot + MyBatis-Plus 服务端，APK 不直连 AI 厂商接口。
- 本地数据仍由 `LocalStore` 承载，并由 `Repository` 隔离。服务端已经具备资料、档案、历史、收藏和审计接口，下一步可以把本地缓存改成服务端同步。
- Android 客户端不会使用 Spring Boot。Spring Boot 作为独立后端服务，用于 AI 代理、账号、会员、计费、后台管理和风控审计。

账号、积分、官方模型和用户自定义模型的闭环设计见 [ACCOUNT_CREDIT_MODEL_FLOW.md](ACCOUNT_CREDIT_MODEL_FLOW.md)。
