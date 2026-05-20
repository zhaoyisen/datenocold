# 约会不冷场 Android APK

基于需求文档实现的 Kotlin + Jetpack Compose + Material 3 原生 Android 应用，并配套 Java Spring Boot 服务端。

## 当前版本

- Android：`1.0.14`
- APK：`dist/DateNoCold-1.0.14-release.apk`
- 服务端：`server/target/datenocold-server-0.1.1.jar`

## 主要能力

- Material 3、深色模式、底部导航、沉浸式状态栏和响应式布局。
- 约会前计划、约会中应急、约会后复盘、话题卡、消息生成、历史与收藏。
- 接入真实高德地图，Android Key 已内置，地图选点不需要终端用户配置 Key。
- AI 不再使用本地安全模板，必须完成模型校验后才允许生成。
- AI 提供两种方式：
  - 官方模型：由服务端内置和托管，生成成功后扣除用户积分。
  - 自定义 API：用户可填写 OpenAI-compatible Base URL、API Key 和多个模型，不消耗平台积分。
- 模型支持普通/思考模式分别校验。若选中模型不支持思考模式，全局思考开关会自动关闭且不可修改。

## APK 如何连接服务端

服务端地址不在 APK 用户页面展示或配置，而是在构建 APK 时注入：

```powershell
$env:DATENOCOLD_SERVER_BASE_URL="https://你的服务端域名"
powershell -ExecutionPolicy Bypass -File tools/build-apk.ps1 -Variant release
```

未设置时默认使用 `http://10.0.2.2:8080`，用于 Android 模拟器连接本机服务端。

本地可安装 release 包使用项目内现有签名生成；应用商店发布前应替换为你的正式生产签名。

## 服务端启动

服务端默认使用 PostgreSQL。部署配置写在 [server/.env](</D:/devlop/project/datenocold/server/.env>)，先把里面的 `POSTGRES_PASSWORD`、`SPRING_DATASOURCE_PASSWORD`、`DATENOCOLD_AI_API_KEY` 改成真实值。

服务端负责官方模型、积分、模型校验、AI 代理、安全审计和用户数据接口。自定义 API 模式由用户自己的三方 Key 直连 OpenAI-compatible 接口。

## 服务端 Docker 镜像

每次改完服务端后构建镜像：

```powershell
powershell -ExecutionPolicy Bypass -File tools/build-server-image.ps1 -Latest -Save
```

默认镜像名：`datenocold-server:0.1.1`。加 `-Save` 会额外导出 `dist/datenocold-server-0.1.1.tar`，可上传服务器后执行：

```powershell
docker load -i datenocold-server-0.1.1.tar
docker compose --env-file server/.env -f server/docker-compose.yml up -d
```

`server/docker-compose.yml` 会同时启动 `datenocold-postgres` 和 `datenocold-server`，PostgreSQL 数据通过 Docker volume 持久化。
