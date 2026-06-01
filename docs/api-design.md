# Adaptive Game Access（AGA）API 设计文档

## 1. 文档说明
本文档定义 Adaptive Game Access（AGA）第一阶段后端接口设计。Phase 1 聚焦于自研 Canvas 训练场内的用户管理、训练会话存储、能力画像生成、辅助配置推荐与训练报告查询，不涉及任何第三方游戏集成。

## 2. 通用约定

### 2.1 接口前缀
- 用户模块：`/api/user`
- 训练模块：`/api/training`
- 画像模块：`/api/profile`
- 辅助配置模块：`/api/assist-config`
- 报告模块：`/api/report`

### 2.2 数据格式
- 请求与响应格式：`application/json`
- 字符编码：`UTF-8`
- 时间字段：建议使用 `yyyy-MM-dd HH:mm:ss`

### 2.3 通用响应结构 CommonResult<T>

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| code | Integer | 是 | 业务状态码，`0` 表示成功，非 `0` 表示失败 |
| message | String | 是 | 响应消息 |
| data | T | 否 | 响应数据 |
| success | Boolean | 是 | 是否成功 |
| timestamp | Long | 是 | 服务端返回时间戳（毫秒） |

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "success": true,
  "timestamp": 1710000000000
}
```

### 2.4 分页结构 PageResult<T>

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| pageNum | Integer | 是 | 当前页码 |
| pageSize | Integer | 是 | 每页条数 |
| total | Long | 是 | 总记录数 |
| pages | Long | 是 | 总页数 |
| list | List<T> | 是 | 当前页数据列表 |

```json
{
  "pageNum": 1,
  "pageSize": 10,
  "total": 25,
  "pages": 3,
  "list": []
}
```

## 3. 数据对象（DTO）定义

### 3.1 UserRegisterReq
| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | String | 是 | 用户名，长度建议 4-50 |
| password | String | 是 | 密码 |
| nickname | String | 否 | 昵称 |
| email | String | 否 | 邮箱 |
| disabilityType | String | 否 | 残障类型，如 `tremor`、`limited_mobility`、`one_handed` |

### 3.2 UserLoginReq
| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | String | 是 | 用户名 |
| password | String | 是 | 密码 |

### 3.3 UserUpdateReq
| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| userId | Long | 是 | 用户 ID |
| nickname | String | 否 | 昵称 |
| email | String | 否 | 邮箱 |
| disabilityType | String | 否 | 残障类型 |
| status | Integer | 否 | 状态，`1=启用`、`0=禁用` |

### 3.4 User
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 主键 |
| username | String | 用户名 |
| nickname | String | 昵称 |
| email | String | 邮箱 |
| disabilityType | String | 残障类型 |
| status | Integer | 状态 |
| createTime | String | 创建时间 |
| updateTime | String | 更新时间 |

### 3.5 TrainingSessionReq
| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| userId | Long | 是 | 用户 ID |
| sessionType | String | 是 | 训练类型：`static_click`、`moving_click`、`tracking`、`reaction` |
| durationMs | Long | 是 | 训练时长（毫秒） |
| hitRate | BigDecimal | 否 | 命中率，范围 0-1 |
| avgClickOffset | BigDecimal | 否 | 平均点击偏移（像素） |
| avgReactionTimeMs | Integer | 否 | 平均反应时间（毫秒） |
| overshootCount | Integer | 否 | 过冲次数 |
| tremorScore | BigDecimal | 否 | 震颤评分，0-100 |
| fatigueScore | BigDecimal | 否 | 疲劳评分，0-100 |
| totalShots | Integer | 否 | 总射击次数 |
| totalHits | Integer | 否 | 命中次数 |
| rawData | String | 否 | 训练原始 JSON 数据 |

### 3.6 TrainingSession
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 会话 ID |
| userId | Long | 用户 ID |
| sessionType | String | 训练类型 |
| durationMs | Long | 训练时长（毫秒） |
| hitRate | BigDecimal | 命中率 |
| avgClickOffset | BigDecimal | 平均点击偏移 |
| avgReactionTimeMs | Integer | 平均反应时间 |
| overshootCount | Integer | 过冲次数 |
| tremorScore | BigDecimal | 震颤评分 |
| fatigueScore | BigDecimal | 疲劳评分 |
| totalShots | Integer | 总射击数 |
| totalHits | Integer | 总命中数 |
| rawData | String | 原始 JSON 数据 |
| createTime | String | 创建时间 |

### 3.7 TrainingStatistics
| 字段 | 类型 | 说明 |
|------|------|------|
| userId | Long | 用户 ID |
| totalSessions | Integer | 总训练次数 |
| totalDurationMs | Long | 总训练时长 |
| avgHitRate | BigDecimal | 平均命中率 |
| avgClickOffset | BigDecimal | 平均点击偏移 |
| avgReactionTimeMs | Integer | 平均反应时间 |
| avgTremorScore | BigDecimal | 平均震颤评分 |
| avgFatigueScore | BigDecimal | 平均疲劳评分 |
| latestTrainingTime | String | 最近训练时间 |

### 3.8 UserProfile
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 画像 ID |
| userId | Long | 用户 ID |
| tremorScore | BigDecimal | 震颤评分 |
| overshootCount | Integer | 过冲次数 |
| clickStability | BigDecimal | 点击稳定性评分 |
| avgReactionTimeMs | Integer | 平均反应时间 |
| fatigueScore | BigDecimal | 疲劳评分 |
| overallScore | BigDecimal | 综合能力评分 |
| recommendation | String | 文本建议 |
| createTime | String | 创建时间 |
| updateTime | String | 更新时间 |

### 3.9 AssistConfigReq
| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| userId | Long | 是 | 用户 ID |
| configName | String | 是 | 配置名称 |
| mouseSmoothing | BigDecimal | 否 | 鼠标平滑参数 |
| fineAimSlowdown | BigDecimal | 否 | 精瞄减速参数 |
| tremorFilter | BigDecimal | 否 | 震颤滤波参数 |
| overshootDamping | BigDecimal | 否 | 过冲阻尼参数 |
| clickDebounceMs | Integer | 否 | 点击去抖延迟 |
| adsToggle | Integer | 否 | 开镜切换，`0=关闭`、`1=开启` |
| sprintToggle | Integer | 否 | 冲刺切换，`0=关闭`、`1=开启` |
| crouchToggle | Integer | 否 | 下蹲切换，`0=关闭`、`1=开启` |
| enabled | Integer | 否 | 是否启用，`0=否`、`1=是` |
| source | String | 否 | 来源：`manual` 或 `system` |

### 3.10 AssistConfig
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 配置 ID |
| userId | Long | 用户 ID |
| configName | String | 配置名称 |
| mouseSmoothing | BigDecimal | 鼠标平滑 |
| fineAimSlowdown | BigDecimal | 精瞄减速 |
| tremorFilter | BigDecimal | 震颤滤波 |
| overshootDamping | BigDecimal | 过冲阻尼 |
| clickDebounceMs | Integer | 点击去抖延迟 |
| adsToggle | Integer | 开镜切换 |
| sprintToggle | Integer | 冲刺切换 |
| crouchToggle | Integer | 下蹲切换 |
| enabled | Integer | 是否启用 |
| source | String | 配置来源 |
| createTime | String | 创建时间 |
| updateTime | String | 更新时间 |

### 3.11 UserReport
| 字段 | 类型 | 说明 |
|------|------|------|
| userId | Long | 用户 ID |
| totalSessions | Integer | 累计训练次数 |
| profile | UserProfile | 当前用户画像 |
| currentAssistConfig | AssistConfig | 当前启用配置 |
| statistics | TrainingStatistics | 训练统计 |
| recentSessions | List<TrainingSession> | 最近训练记录 |
| summary | String | 报告摘要 |

### 3.12 SessionReport
| 字段 | 类型 | 说明 |
|------|------|------|
| sessionId | Long | 训练会话 ID |
| session | TrainingSession | 训练会话详情 |
| strengths | List<String> | 本次训练表现较好的维度 |
| risks | List<String> | 需重点关注的问题 |
| recommendations | List<String> | 后续训练或参数调整建议 |
| chartData | String | 图表展示所需 JSON 数据 |

## 4. 用户模块（/api/user）

| Method | Path | Description | Request | Response |
|--------|------|-------------|---------|----------|
| POST | /register | 注册用户 | UserRegisterReq | CommonResult<User> |
| POST | /login | 用户登录 | UserLoginReq | CommonResult<User> |
| GET | /current | 获取当前用户 | userId（query） | CommonResult<User> |
| PUT | /profile-basic | 更新基础资料 | UserUpdateReq | CommonResult<Void> |

### 4.1 POST /api/user/register
**说明**：创建新用户。

**请求示例**
```json
{
  "username": "demo",
  "password": "123456",
  "nickname": "Demo User",
  "email": "demo@example.com",
  "disabilityType": "tremor"
}
```

**响应示例**
```json
{
  "code": 0,
  "message": "success",
  "success": true,
  "timestamp": 1710000000000,
  "data": {
    "id": 1,
    "username": "demo",
    "nickname": "Demo User",
    "email": "demo@example.com",
    "disabilityType": "tremor",
    "status": 1,
    "createTime": "2025-01-01 10:00:00",
    "updateTime": "2025-01-01 10:00:00"
  }
}
```

### 4.2 POST /api/user/login
**说明**：基于用户名和密码登录。

### 4.3 GET /api/user/current
**说明**：根据 `userId` 查询当前用户信息。

**请求参数**
| 参数 | 位置 | 类型 | 必填 | 说明 |
|------|------|------|------|------|
| userId | query | Long | 是 | 用户 ID |

### 4.4 PUT /api/user/profile-basic
**说明**：更新用户基础资料。

## 5. 训练模块（/api/training）

| Method | Path | Description | Request | Response |
|--------|------|-------------|---------|----------|
| POST | /session | 保存训练会话 | TrainingSessionReq | CommonResult<Long> |
| GET | /session/page | 分页查询训练会话 | userId, pageNum, pageSize | CommonResult<PageResult<TrainingSession>> |
| GET | /session/{id} | 获取训练详情 | id（path） | CommonResult<TrainingSession> |
| GET | /statistics | 训练统计 | userId（query） | CommonResult<TrainingStatistics> |

### 5.1 POST /api/training/session
**说明**：保存单次训练结果，返回训练会话 ID。

### 5.2 GET /api/training/session/page
**请求参数**
| 参数 | 位置 | 类型 | 必填 | 说明 |
|------|------|------|------|------|
| userId | query | Long | 是 | 用户 ID |
| pageNum | query | Integer | 是 | 页码 |
| pageSize | query | Integer | 是 | 每页条数 |

### 5.3 GET /api/training/session/{id}
**请求参数**
| 参数 | 位置 | 类型 | 必填 | 说明 |
|------|------|------|------|------|
| id | path | Long | 是 | 训练会话 ID |

### 5.4 GET /api/training/statistics
**请求参数**
| 参数 | 位置 | 类型 | 必填 | 说明 |
|------|------|------|------|------|
| userId | query | Long | 是 | 用户 ID |

## 6. 画像模块（/api/profile）

| Method | Path | Description | Request | Response |
|--------|------|-------------|---------|----------|
| POST | /generate/{userId} | 生成用户画像 | userId（path） | CommonResult<UserProfile> |
| GET | /current | 获取当前画像 | userId（query） | CommonResult<UserProfile> |
| GET | /{userId} | 根据 userId 获取画像 | userId（path） | CommonResult<UserProfile> |

### 6.1 POST /api/profile/generate/{userId}
**说明**：根据用户历史训练数据生成或刷新用户能力画像。

### 6.2 GET /api/profile/current
**请求参数**
| 参数 | 位置 | 类型 | 必填 | 说明 |
|------|------|------|------|------|
| userId | query | Long | 是 | 用户 ID |

### 6.3 GET /api/profile/{userId}
**请求参数**
| 参数 | 位置 | 类型 | 必填 | 说明 |
|------|------|------|------|------|
| userId | path | Long | 是 | 用户 ID |

## 7. 辅助配置模块（/api/assist-config）

| Method | Path | Description | Request | Response |
|--------|------|-------------|---------|----------|
| POST | /recommend/{userId} | 生成推荐配置 | userId（path） | CommonResult<AssistConfig> |
| POST | / | 创建配置 | AssistConfigReq | CommonResult<Long> |
| PUT | /{id} | 更新配置 | id + AssistConfigReq | CommonResult<Void> |
| GET | /list | 配置列表 | userId（query） | CommonResult<List<AssistConfig>> |
| GET | /current | 获取已启用配置 | userId（query） | CommonResult<AssistConfig> |
| PUT | /{id}/enable | 启用配置 | id（path） | CommonResult<Void> |
| DELETE | /{id} | 删除配置 | id（path） | CommonResult<Void> |

### 7.1 POST /api/assist-config/recommend/{userId}
**说明**：基于用户画像与最近训练数据生成系统推荐配置。

### 7.2 POST /api/assist-config/
**说明**：创建自定义配置。

### 7.3 PUT /api/assist-config/{id}
**说明**：更新指定配置。

### 7.4 GET /api/assist-config/list
**请求参数**
| 参数 | 位置 | 类型 | 必填 | 说明 |
|------|------|------|------|------|
| userId | query | Long | 是 | 用户 ID |

### 7.5 GET /api/assist-config/current
**请求参数**
| 参数 | 位置 | 类型 | 必填 | 说明 |
|------|------|------|------|------|
| userId | query | Long | 是 | 用户 ID |

### 7.6 PUT /api/assist-config/{id}/enable
**说明**：启用指定配置，同时应将该用户其他配置置为未启用。

### 7.7 DELETE /api/assist-config/{id}
**说明**：逻辑删除指定配置。

## 8. 报告模块（/api/report）

| Method | Path | Description | Request | Response |
|--------|------|-------------|---------|----------|
| GET | /user/{userId} | 用户报告 | userId（path） | CommonResult<UserReport> |
| GET | /session/{sessionId} | 单次训练报告 | sessionId（path） | CommonResult<SessionReport> |

### 8.1 GET /api/report/user/{userId}
**说明**：汇总用户画像、当前配置、历史训练统计与最近训练记录。

### 8.2 GET /api/report/session/{sessionId}
**说明**：返回单次训练的详细分析结果与建议。

## 9. 错误码建议

| code | 含义 |
|------|------|
| 0 | 成功 |
| 40001 | 参数校验失败 |
| 40004 | 数据不存在 |
| 40009 | 用户名已存在 |
| 40100 | 登录失败或认证无效 |
| 40300 | 无权限访问 |
| 50000 | 系统内部错误 |

## 10. 设计说明
1. Phase 1 所有训练数据均来自自研 Canvas 训练场。
2. 推荐结果为规则式计算结果，不使用 AI 模型。
3. 所有接口仅服务于训练、分析、画像和参数建议流程，不与第三方游戏交互。
