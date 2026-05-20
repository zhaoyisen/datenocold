# 账号、积分、模型调用闭环设计

本文档是《约会不冷场》正式产品化的服务端与 APK 闭环补充需求。后续涉及登录、用户管理、积分、官方模型、自定义模型和 AI 调用链路的代码实现，先以本文档为准。

## 1. 背景

全量需求文档已经明确：

- API Key 不得写死在 APK 前端。
- AI 请求通过后端代理。
- 后续需要用户管理、会员/计费、模型输出抽检和后台运营。

当前实现已经具备：

- Java Spring Boot + MyBatis-Plus 服务端。
- PostgreSQL 部署方案。
- 官方模型配置表和后台模型配置页面。
- 官方模型调用时按模型 `creditCost` 扣积分。
- 管理员通过后台 Token 访问管理接口。

当前缺口：

- APK 没有正式登录/注册流程。
- 服务端没有账号密码、访问令牌、用户状态管理。
- 用户积分可以赠送，但后台还没有用户列表和积分流水。
- 官方模型走服务端代理，自定义三方 API 仍由 APK 直连，链路不统一。
- APK 仍以本地 `userId` 作为身份，不适合作为正式服务端账号体系。

## 2. 产品目标

正式闭环版本需要达成：

1. 用户必须登录后才能使用 AI 生成、模型校验、历史同步、收藏同步等联网能力。
2. 官方模型由服务端管理员配置，用户使用官方模型消耗平台积分。
3. 用户不购买或没有积分时，可以配置自己的 OpenAI 兼容三方模型，服务端代为调用，不消耗平台积分。
4. APK 不直接请求任何 AI 厂商接口，所有 AI 请求统一发到 DateNoCold 服务端。
5. 服务端后台可以查看用户、查看积分余额、赠送积分、查看积分流水。
6. 服务端每个官方模型都可以独立配置 Base URL、模型名、思考模型名、API Key、是否支持思考模式、积分/次、启用状态。
7. 模型校验必须真实请求模型接口，通过后 APK 才允许选择该模型进行生成。

## 3. 目标调用链路

### 3.1 官方模型

```text
APK
  -> DateNoCold Server /api/v1/ai/generate
  -> official_model_config 指定的 OpenAI 兼容接口
  -> 扣除 user_credit.balance
  -> 保存 ai_generation
  -> 返回结构化建议
```

扣费规则：

- 只在生成成功后扣费。
- 生成失败、模型超时、服务端安全拦截不扣费。
- 命中输出安全改写但生成成功，仍按一次成功生成扣费。
- 扣费金额取官方模型配置中的 `credit_cost`。

### 3.2 用户自定义模型

```text
APK
  -> DateNoCold Server /api/v1/ai/generate
  -> 当前用户保存的 custom_model_config
  -> 用户自己的 OpenAI 兼容接口
  -> 不扣平台积分
  -> 保存 ai_generation
  -> 返回结构化建议
```

安全规则：

- APK 可以录入用户自己的 Base URL、API Key、模型名和思考模型名。
- API Key 提交到服务端后加密保存，APK 不再直连三方模型。
- 服务端返回自定义模型列表时只返回 Key 是否已配置和脱敏预览，不返回完整 Key。
- 用户只能访问自己的自定义模型配置。

## 4. 账号体系

### 4.1 登录方式

本闭环版本先实现账号密码登录：

- 注册：手机号或邮箱 + 密码 + 昵称。
- 登录：账号 + 密码。
- 后续可以扩展短信验证码、微信登录、Apple/Google 登录。

账号字段规则：

- `account` 支持手机号或邮箱格式。
- 密码服务端只保存哈希，不保存明文。
- 密码最小长度 8 位。
- 昵称注册时可为空，服务端生成默认昵称。

### 4.2 登录态

登录成功后服务端返回访问令牌：

```json
{
  "token": "jwt_or_random_session_token",
  "user": {
    "userId": "u_xxx",
    "account": "demo@example.com",
    "nickname": "小明",
    "membershipStatus": "FREE",
    "creditBalance": 20
  }
}
```

APK 保存：

- `accessToken`
- `userId`
- `account`
- `nickname`
- `creditBalance`

后续请求统一带：

```http
Authorization: Bearer <accessToken>
```

### 4.3 未登录状态

未登录时：

- 可以进入登录/注册页。
- 可以查看基本产品界面和本地说明。
- 不允许 AI 生成。
- 不允许模型校验。
- 不允许同步官方模型。
- 不允许查看服务端历史、收藏、档案。

AI 按钮未登录时跳转登录页，不展示 API Key 或服务端地址配置。

## 5. 数据表设计

### 5.1 account_user

正式账号表。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| user_id | varchar(64) | 用户 ID，主键 |
| account | varchar(160) | 手机号或邮箱，唯一 |
| password_hash | varchar(255) | 密码哈希 |
| nickname | varchar(120) | 昵称 |
| status | varchar(32) | ACTIVE / DISABLED |
| membership_status | varchar(32) | FREE / VIP |
| created_at | timestamp | 创建时间 |
| updated_at | timestamp | 更新时间 |
| last_login_at | timestamp | 最近登录时间 |

说明：

- 现有 `user_profile` 继续保存约会风格、城市、语气等业务资料。
- `account_user.user_id` 与 `user_profile.user_id` 一一对应。

### 5.2 user_credit

现有积分余额表保留。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| user_id | varchar(64) | 用户 ID，主键 |
| balance | int | 当前积分余额 |
| updated_at | timestamp | 更新时间 |

### 5.3 credit_transaction

新增积分流水表。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | varchar(64) | 流水 ID |
| user_id | varchar(64) | 用户 ID |
| type | varchar(32) | INIT / ADMIN_GRANT / OFFICIAL_AI_CONSUME / REFUND |
| amount | int | 正数为增加，负数为扣减 |
| balance_after | int | 变动后余额 |
| related_id | varchar(64) | 关联生成记录、订单或后台操作 ID |
| reason | varchar(500) | 变动原因 |
| created_at | timestamp | 创建时间 |

规则：

- 注册初始化积分写一条 `INIT`。
- 后台赠送积分写 `ADMIN_GRANT`。
- 官方模型生成成功扣费写 `OFFICIAL_AI_CONSUME`。
- 后续如果生成失败后补偿，写 `REFUND`。

### 5.4 official_model_config

现有官方模型配置表保留并作为后台模型配置来源。

关键字段：

- `base_url`
- `model_name`
- `thinking_model_name`
- `api_key`
- `supports_thinking`
- `credit_cost`
- `enabled`
- `sort_order`

### 5.5 custom_model_config

新增用户自定义模型配置表。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | varchar(64) | 配置 ID |
| user_id | varchar(64) | 用户 ID |
| display_name | varchar(120) | 用户自定义名称 |
| base_url | varchar(500) | OpenAI 兼容 Base URL |
| model_name | varchar(160) | 普通模型名 |
| thinking_model_name | varchar(160) | 思考模型名 |
| encrypted_api_key | text | 加密后的 API Key |
| api_key_preview | varchar(32) | 脱敏预览 |
| supports_thinking | boolean | 用户声明是否支持思考 |
| normal_verified | boolean | 普通模式是否校验通过 |
| thinking_verified | boolean | 思考模式是否校验通过 |
| enabled | boolean | 是否启用 |
| created_at | timestamp | 创建时间 |
| updated_at | timestamp | 更新时间 |

加密要求：

- 使用服务端环境变量 `DATENOCOLD_KEY_ENCRYPTION_SECRET` 派生加密密钥。
- 使用 AES-GCM 或等效认证加密。
- 如果环境变量未配置，禁止保存用户自定义 API Key。

## 6. 服务端接口设计

### 6.1 用户认证

#### 注册

```http
POST /api/v1/auth/register
```

请求：

```json
{
  "account": "demo@example.com",
  "password": "password123",
  "nickname": "小明"
}
```

响应：

```json
{
  "token": "token",
  "user": {
    "userId": "u_xxx",
    "account": "demo@example.com",
    "nickname": "小明",
    "membershipStatus": "FREE",
    "creditBalance": 20
  }
}
```

#### 登录

```http
POST /api/v1/auth/login
```

请求：

```json
{
  "account": "demo@example.com",
  "password": "password123"
}
```

响应同注册。

#### 当前用户

```http
GET /api/v1/me
Authorization: Bearer <token>
```

响应当前账号资料、业务资料、积分余额。

### 6.2 用户资料

现有用户资料接口迁移为登录态优先：

```http
GET /api/v1/me/profile
PUT /api/v1/me/profile
```

兼容期内可以保留：

```http
GET /api/v1/users/{userId}/profile
```

但正式客户端只使用 `/api/v1/me/*`。

### 6.3 官方模型

```http
GET /api/v1/ai/models
Authorization: Bearer <token>
```

响应：

```json
{
  "models": [
    {
      "id": "deepseek-chat",
      "displayName": "DeepSeek Chat",
      "name": "deepseek-chat",
      "supportsThinking": true,
      "creditCost": 2,
      "description": "Balanced official model"
    }
  ],
  "creditBalance": 20
}
```

### 6.4 用户自定义模型

#### 列表

```http
GET /api/v1/me/custom-models
Authorization: Bearer <token>
```

#### 新增或保存

```http
POST /api/v1/me/custom-models
Authorization: Bearer <token>
```

请求：

```json
{
  "id": "",
  "displayName": "我的 DeepSeek",
  "baseUrl": "https://api.deepseek.com/v1",
  "modelName": "deepseek-chat",
  "thinkingModelName": "deepseek-reasoner",
  "apiKey": "sk-xxx",
  "supportsThinking": true,
  "enabled": true
}
```

规则：

- 新建时 `apiKey` 必填。
- 更新时 `apiKey` 留空表示保留原 Key。
- 响应不返回完整 `apiKey`。

#### 删除

```http
DELETE /api/v1/me/custom-models/{id}
Authorization: Bearer <token>
```

### 6.5 模型校验

```http
POST /api/v1/ai/validate-model
Authorization: Bearer <token>
```

请求：

```json
{
  "provider": "OFFICIAL",
  "modelId": "deepseek-chat",
  "thinkingEnabled": false
}
```

自定义模型请求：

```json
{
  "provider": "CUSTOM",
  "modelId": "custom_xxx",
  "thinkingEnabled": true
}
```

规则：

- 官方模型用 `official_model_config` 中的 Key 校验。
- 自定义模型用当前用户自己的加密 Key 解密后校验。
- 思考模式校验必须检查真实思考证据，例如 `reasoning_content`、`reasoning`、`completion_tokens_details.reasoning_tokens` 或明确的 reasoner 模型。
- 校验成功后更新模型验证状态。

### 6.6 AI 生成

```http
POST /api/v1/ai/generate
Authorization: Bearer <token>
```

请求：

```json
{
  "provider": "OFFICIAL",
  "modelId": "deepseek-chat",
  "thinkingEnabled": false,
  "type": "date_plan",
  "title": "第一次见面",
  "details": {
    "城市": "上海",
    "预算": "300"
  }
}
```

自定义模型：

```json
{
  "provider": "CUSTOM",
  "modelId": "custom_xxx",
  "thinkingEnabled": true,
  "type": "date_plan",
  "title": "第一次见面",
  "details": {
    "城市": "上海",
    "预算": "300"
  }
}
```

规则：

- 未登录返回 `401 UNAUTHORIZED`。
- 官方模型积分不足返回 `402 INSUFFICIENT_CREDITS`。
- 模型未校验返回 `400 MODEL_NOT_VERIFIED`。
- 模型不支持思考但请求思考返回 `400 THINKING_NOT_SUPPORTED`。
- 自定义模型不扣积分。
- 所有 AI 生成保存到 `ai_generation`。

### 6.7 后台用户管理

后台继续使用 `/admin` 静态页面，管理 API 使用管理员凭证保护。

#### 用户列表

```http
GET /api/v1/admin/users?keyword=&page=1&pageSize=20
X-Admin-Token: <admin-token>
```

响应包含：

- 用户 ID
- 账号
- 昵称
- 状态
- 会员状态
- 积分余额
- 注册时间
- 最近登录时间

#### 赠送积分

```http
POST /api/v1/admin/users/{userId}/credits/grant
X-Admin-Token: <admin-token>
```

请求：

```json
{
  "amount": 100,
  "reason": "运营赠送"
}
```

#### 积分流水

```http
GET /api/v1/admin/users/{userId}/credit-transactions
X-Admin-Token: <admin-token>
```

### 6.8 后台模型管理

现有接口保留：

```http
GET /api/v1/admin/models
POST /api/v1/admin/models
DELETE /api/v1/admin/models/{id}
```

后台页面需要显示和编辑：

- 显示名称
- Base URL
- 普通模型名
- 思考模型名
- API Key 配置状态
- 是否支持思考模式
- 积分/次
- 启用状态
- 排序

## 7. APK 页面流程

### 7.1 启动流程

```text
打开 APK
  -> 读取本地 token
  -> 有 token：GET /api/v1/me
      -> 成功进入主界面
      -> 失败清空登录态，进入登录页
  -> 无 token：进入登录/注册页
```

### 7.2 登录/注册页

页面要求：

- Material 3 风格。
- 深色模式适配。
- 不放营销型大 Hero。
- 表单字段：账号、密码、昵称。
- 登录和注册可以使用 Tab 或切换控件。
- 错误提示明确，例如账号已存在、密码错误、网络不可用。

### 7.3 我的页面

我的页面顶部显示账户卡片：

- 昵称
- 账号
- 当前积分
- 会员状态
- 同步按钮
- 退出登录

AI 设置区域：

- 官方模型：只展示服务端返回的模型，显示积分/次。
- 自定义模型：用户可配置自己的三方 API，但保存和校验都走服务端。
- 全局模型选择：只能选择已经校验通过的模型。
- 思考模式：如果当前模型不支持或未通过思考校验，则开关关闭且不可修改。

### 7.4 生成入口

所有生成入口统一判断：

- 未登录：跳转登录页。
- 未选择模型：跳转 AI 设置。
- 模型未校验：跳转模型校验。
- 官方模型积分不足：提示购买或切换自定义 API。
- 网络不可用：提示稍后重试。

## 8. 管理后台页面流程

管理后台分为三个 Tab：

1. 用户
2. 官方模型
3. 审计

### 8.1 用户 Tab

功能：

- 搜索用户。
- 查看积分余额。
- 查看注册时间和最近登录时间。
- 赠送积分。
- 查看积分流水。

### 8.2 官方模型 Tab

沿用当前模型配置能力，并补充：

- 保存前校验必填项。
- API Key 留空保留原值。
- 支持一键校验普通模式。
- 支持一键校验思考模式。

### 8.3 审计 Tab

显示：

- 安全拦截事件。
- AI 输出风险事件。
- 高风险用户输入摘要。

不显示完整隐私文本，只显示必要摘要。

## 9. 环境配置

新增或确认 `.env` 配置：

```env
# JWT or session signing secret. Use a long random string in production.
DATENOCOLD_AUTH_SECRET=change-this-auth-secret

# API key encryption secret for user custom model keys.
DATENOCOLD_KEY_ENCRYPTION_SECRET=change-this-32-byte-or-longer-secret

# Initial credits for new registered users.
DATENOCOLD_INITIAL_CREDITS=20

# Admin token for the first admin console version.
DATENOCOLD_ADMIN_TOKEN=change-this-admin-token
```

要求：

- 生产环境必须修改上述所有默认值。
- `DATENOCOLD_KEY_ENCRYPTION_SECRET` 丢失后，已保存的用户自定义 API Key 无法解密。
- `.env` 不提交 Git。

## 10. 实现顺序

### 阶段一：服务端账号与积分闭环

1. 新增账号表、积分流水表、自定义模型表。
2. 实现注册、登录、当前用户接口。
3. 现有 AI 接口改为登录态认证。
4. 积分初始化、赠送、扣费都写流水。
5. 管理后台增加用户列表、赠送积分、积分流水。

### 阶段二：统一 AI 代理

1. 官方模型继续走服务端模型配置。
2. 自定义模型从 APK 直连改为服务端代理。
3. 自定义 API Key 加密保存。
4. 模型校验结果保存到服务端。
5. APK 模型列表从服务端合并官方模型和用户自定义模型。

### 阶段三：APK 登录和账户体验

1. 新增登录/注册界面。
2. 本地保存 token 和账户摘要。
3. 启动时自动校验登录态。
4. 我的页面显示账户和积分。
5. 所有生成入口接入登录和模型可用性判断。

### 阶段四：发布与运维

1. Jenkins 从 Git 拉取代码。
2. Jenkins 构建服务端 Docker 镜像。
3. Jenkins 推送镜像或在服务器本地加载镜像。
4. Docker Compose 滚动更新服务端。
5. APK 按服务端域名重新构建。

## 11. 验收标准

### 11.1 用户侧

- 新用户可以注册并自动获得初始积分。
- 用户可以登录、退出登录、重新打开 APK 后保持登录态。
- 未登录时不能进行 AI 生成。
- 官方模型列表来自服务端。
- 官方模型生成成功后积分减少对应 `creditCost`。
- 积分不足时不能继续使用官方模型。
- 用户可以配置自定义三方模型，校验通过后生成不扣平台积分。
- APK 不直接访问任何 AI 厂商接口。

### 11.2 管理侧

- 管理员可以查看用户列表。
- 管理员可以给指定用户赠送积分。
- 管理员可以查看用户积分流水。
- 管理员可以配置每个官方模型的积分/次。
- 管理员可以启用或停用官方模型。
- APK 只展示启用的官方模型。

### 11.3 安全与隐私

- 用户密码不明文保存。
- 用户自定义 API Key 不明文返回给 APK。
- 服务端日志不打印完整 API Key。
- 未授权请求返回 401。
- 用户不能访问其他用户的资料、模型配置、历史记录。
- 后台接口必须携带管理员凭证。

## 12. 暂不包含

以下内容不在本闭环版本实现：

- 微信/支付宝真实支付。
- 短信验证码。
- 第三方 OAuth 登录。
- 多管理员角色权限系统。
- 退款和订单系统。
- 企业级密钥轮换。

这些能力可以在账号、积分、模型闭环稳定后继续补。
