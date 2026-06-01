# Adaptive Game Access（AGA）数据库设计文档

## 1. 设计说明
本数据库设计服务于 Adaptive Game Access（AGA）第一阶段。系统聚焦于自研 Canvas 训练场中的用户管理、训练数据记录、能力画像生成、辅助配置管理以及输入事件存储，不涉及任何第三方游戏进程交互。

## 2. 设计原则
1. **围绕训练场闭环设计**：所有数据均来自平台自研训练场。
2. **支持画像与推荐**：表结构覆盖训练、画像、配置、报告所需数据。
3. **便于统计分析**：保留关键指标与必要原始数据。
4. **保留扩展空间**：可为后续训练模式、规则引擎和官方可访问性接口扩展。
5. **逻辑删除优先**：核心业务表采用 `deleted` 字段支持软删除。

## 3. 表清单
- `aga_user`：用户表
- `aga_training_session`：训练会话表
- `aga_user_profile`：用户能力画像表
- `aga_assist_config`：辅助配置表
- `aga_input_event`：输入事件表（Phase 1 可选）

## 4. 数据表设计

### 4.1 aga_user

| Column | Type | Nullable | Default | Description |
|--------|------|----------|---------|-------------|
| id | bigint | NO | AUTO_INCREMENT | Primary key |
| username | varchar(50) | NO |  | Username |
| password | varchar(100) | NO |  | Password |
| nickname | varchar(50) | YES | NULL | Nickname |
| email | varchar(100) | YES | NULL | Email |
| disability_type | varchar(50) | YES | NULL | Disability type |
| status | tinyint | NO | 1 | Status 1=active |
| deleted | tinyint | NO | 0 | Logical delete |
| create_time | datetime | NO | CURRENT_TIMESTAMP | Created |
| update_time | datetime | NO | CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | Updated |

**DDL**
```sql
CREATE TABLE IF NOT EXISTS `aga_user` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL COMMENT 'username',
  `password` varchar(100) NOT NULL COMMENT 'password',
  `nickname` varchar(50) DEFAULT NULL COMMENT 'nickname',
  `email` varchar(100) DEFAULT NULL COMMENT 'email',
  `disability_type` varchar(50) DEFAULT NULL COMMENT 'disability type: tremor, limited_mobility, one_handed',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT 'status: 1=active, 0=disabled',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT 'logical delete: 0=no, 1=yes',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_email` (`email`),
  KEY `idx_disability_type` (`disability_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='user table';
```

### 4.2 aga_training_session

| Column | Type | Description |
|--------|------|-------------|
| id | bigint | PK |
| user_id | bigint | FK to user |
| session_type | varchar(30) | Training type |
| duration_ms | bigint | Duration in ms |
| hit_rate | decimal(5,4) | Hit rate 0-1 |
| avg_click_offset | decimal(10,2) | Avg click offset pixels |
| avg_reaction_time_ms | int | Avg reaction time ms |
| overshoot_count | int | Overshoot count |
| tremor_score | decimal(5,2) | Tremor score 0-100 |
| fatigue_score | decimal(5,2) | Fatigue score 0-100 |
| total_shots | int | Total shots |
| total_hits | int | Total hits |
| raw_data | text | JSON raw data |
| deleted | tinyint | Logical delete |
| create_time | datetime | Created |

**DDL**
```sql
CREATE TABLE IF NOT EXISTS `aga_training_session` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT 'user id',
  `session_type` varchar(30) NOT NULL COMMENT 'type: static_click, moving_click, tracking, reaction',
  `duration_ms` bigint NOT NULL DEFAULT 0 COMMENT 'duration in ms',
  `hit_rate` decimal(5,4) DEFAULT 0 COMMENT 'hit rate 0-1',
  `avg_click_offset` decimal(10,2) DEFAULT 0 COMMENT 'avg click offset pixels',
  `avg_reaction_time_ms` int DEFAULT 0 COMMENT 'avg reaction time ms',
  `overshoot_count` int DEFAULT 0 COMMENT 'overshoot count',
  `tremor_score` decimal(5,2) DEFAULT 0 COMMENT 'tremor score 0-100',
  `fatigue_score` decimal(5,2) DEFAULT 0 COMMENT 'fatigue score 0-100',
  `total_shots` int DEFAULT 0 COMMENT 'total shots',
  `total_hits` int DEFAULT 0 COMMENT 'total hits',
  `raw_data` text COMMENT 'JSON raw mouse data',
  `deleted` tinyint NOT NULL DEFAULT 0,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_session_type` (`session_type`),
  KEY `idx_user_time` (`user_id`, `create_time`),
  CONSTRAINT `fk_training_session_user` FOREIGN KEY (`user_id`) REFERENCES `aga_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='training session table';
```

### 4.3 aga_user_profile

| Column | Type | Nullable | Default | Description |
|--------|------|----------|---------|-------------|
| id | bigint | NO | AUTO_INCREMENT | Primary key |
| user_id | bigint | NO |  | User ID |
| tremor_score | decimal(5,2) | YES | 0 | Tremor score |
| overshoot_count | int | YES | 0 | Overshoot count |
| click_stability | decimal(5,2) | YES | 0 | Click stability score |
| avg_reaction_time_ms | int | YES | 0 | Average reaction time |
| fatigue_score | decimal(5,2) | YES | 0 | Fatigue score |
| overall_score | decimal(5,2) | YES | 0 | Overall score |
| recommendation | text | YES | NULL | Recommendation summary |
| deleted | tinyint | NO | 0 | Logical delete |
| create_time | datetime | NO | CURRENT_TIMESTAMP | Created |
| update_time | datetime | NO | CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | Updated |

**DDL**
```sql
CREATE TABLE IF NOT EXISTS `aga_user_profile` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `tremor_score` decimal(5,2) DEFAULT 0,
  `overshoot_count` int DEFAULT 0,
  `click_stability` decimal(5,2) DEFAULT 0,
  `avg_reaction_time_ms` int DEFAULT 0,
  `fatigue_score` decimal(5,2) DEFAULT 0,
  `overall_score` decimal(5,2) DEFAULT 0,
  `recommendation` text,
  `deleted` tinyint NOT NULL DEFAULT 0,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_user_update_time` (`user_id`, `update_time`),
  CONSTRAINT `fk_user_profile_user` FOREIGN KEY (`user_id`) REFERENCES `aga_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='user ability profile';
```

### 4.4 aga_assist_config

| Column | Type | Nullable | Default | Description |
|--------|------|----------|---------|-------------|
| id | bigint | NO | AUTO_INCREMENT | Primary key |
| user_id | bigint | NO |  | User ID |
| config_name | varchar(100) | NO |  | Config name |
| mouse_smoothing | decimal(5,2) | YES | 0 | Mouse smoothing |
| fine_aim_slowdown | decimal(5,2) | YES | 0 | Fine aim slowdown |
| tremor_filter | decimal(5,2) | YES | 0 | Tremor filter |
| overshoot_damping | decimal(5,2) | YES | 0 | Overshoot damping |
| click_debounce_ms | int | YES | 0 | Click debounce milliseconds |
| ads_toggle | tinyint | YES | 0 | ADS toggle |
| sprint_toggle | tinyint | YES | 0 | Sprint toggle |
| crouch_toggle | tinyint | YES | 0 | Crouch toggle |
| enabled | tinyint | YES | 0 | Enabled flag |
| source | varchar(20) | YES | manual | Source |
| deleted | tinyint | NO | 0 | Logical delete |
| create_time | datetime | NO | CURRENT_TIMESTAMP | Created |
| update_time | datetime | NO | CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | Updated |

**DDL**
```sql
CREATE TABLE IF NOT EXISTS `aga_assist_config` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `config_name` varchar(100) NOT NULL,
  `mouse_smoothing` decimal(5,2) DEFAULT 0,
  `fine_aim_slowdown` decimal(5,2) DEFAULT 0,
  `tremor_filter` decimal(5,2) DEFAULT 0,
  `overshoot_damping` decimal(5,2) DEFAULT 0,
  `click_debounce_ms` int DEFAULT 0,
  `ads_toggle` tinyint DEFAULT 0,
  `sprint_toggle` tinyint DEFAULT 0,
  `crouch_toggle` tinyint DEFAULT 0,
  `enabled` tinyint DEFAULT 0,
  `source` varchar(20) DEFAULT 'manual',
  `deleted` tinyint NOT NULL DEFAULT 0,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_user_enabled` (`user_id`, `enabled`),
  KEY `idx_source` (`source`),
  CONSTRAINT `fk_assist_config_user` FOREIGN KEY (`user_id`) REFERENCES `aga_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='assist config table';
```

### 4.5 aga_input_event（Phase 1 可选）

| Column | Type | Nullable | Default | Description |
|--------|------|----------|---------|-------------|
| id | bigint | NO | AUTO_INCREMENT | Primary key |
| session_id | bigint | NO |  | Session ID |
| event_type | varchar(30) | YES | NULL | Event type |
| x | decimal(10,2) | YES | NULL | Pointer X |
| y | decimal(10,2) | YES | NULL | Pointer Y |
| target_x | decimal(10,2) | YES | NULL | Target X |
| target_y | decimal(10,2) | YES | NULL | Target Y |
| timestamp_ms | bigint | YES | NULL | Relative timestamp |
| extra | text | YES | NULL | Extra JSON |
| create_time | datetime | NO | CURRENT_TIMESTAMP | Created |

**DDL**
```sql
CREATE TABLE IF NOT EXISTS `aga_input_event` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `session_id` bigint NOT NULL,
  `event_type` varchar(30) DEFAULT NULL,
  `x` decimal(10,2) DEFAULT NULL,
  `y` decimal(10,2) DEFAULT NULL,
  `target_x` decimal(10,2) DEFAULT NULL,
  `target_y` decimal(10,2) DEFAULT NULL,
  `timestamp_ms` bigint DEFAULT NULL,
  `extra` text,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_session_id` (`session_id`),
  KEY `idx_event_type` (`event_type`),
  KEY `idx_session_time` (`session_id`, `timestamp_ms`),
  CONSTRAINT `fk_input_event_session` FOREIGN KEY (`session_id`) REFERENCES `aga_training_session` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='input event table';
```

## 5. ER 图文字描述
- `aga_user` 为核心主表。
- 一个 `aga_user` 可以对应多条 `aga_training_session` 记录，关系为 **1:N**。
- 一个 `aga_user` 可以对应多条 `aga_user_profile` 历史画像记录，关系为 **1:N**；业务上通常取最新一条作为当前画像。
- 一个 `aga_user` 可以对应多条 `aga_assist_config` 记录，关系为 **1:N**；同一时刻通常仅允许一条配置处于启用状态。
- 一条 `aga_training_session` 可以对应多条 `aga_input_event` 记录，关系为 **1:N**。

可表示为：

```text
aga_user (1) -------- (N) aga_training_session
aga_user (1) -------- (N) aga_user_profile
aga_user (1) -------- (N) aga_assist_config
aga_training_session (1) -------- (N) aga_input_event
```

## 6. 索引设计建议
1. 用户表对 `username` 建立唯一索引，保证登录标识唯一。
2. 训练会话表对 `user_id`、`session_type`、`user_id + create_time` 建立索引，便于查询历史训练与统计。
3. 画像表对 `user_id + update_time` 建立联合索引，便于获取最新画像。
4. 辅助配置表对 `user_id + enabled` 建立索引，便于快速获取当前生效配置。
5. 输入事件表对 `session_id + timestamp_ms` 建立索引，便于按训练时间线回放分析。

## 7. 设计补充说明
- `raw_data` 与 `extra` 建议存储 JSON 字符串，用于承载灵活训练事件结构。
- Phase 1 推荐逻辑采用规则式算法，因此训练会话表与画像表中的聚合字段非常关键。
- 本数据库设计仅支持平台自研训练场的数据分析与建议生成，不与第三方游戏进程进行任何数据交互。
