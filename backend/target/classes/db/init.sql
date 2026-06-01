CREATE DATABASE IF NOT EXISTS adaptive_game_access DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE adaptive_game_access;

-- User table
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

-- Training session table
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

-- User profile table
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

-- Assist config table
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

-- Input event table (optional phase 1)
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

-- Sample data (idempotent)
INSERT INTO `aga_user` (`id`, `username`, `password`, `nickname`, `email`, `disability_type`) VALUES
(1, 'demo', '123456', 'Demo User', 'demo@example.com', 'tremor'),
(2, 'test', '123456', 'Test User', 'test@example.com', 'limited_mobility')
ON DUPLICATE KEY UPDATE
  `password` = VALUES(`password`),
  `nickname` = VALUES(`nickname`),
  `email` = VALUES(`email`),
  `disability_type` = VALUES(`disability_type`),
  `deleted` = 0,
  `status` = 1;

INSERT INTO `aga_assist_config` (
  `id`, `user_id`, `config_name`, `mouse_smoothing`, `fine_aim_slowdown`, `tremor_filter`, `overshoot_damping`, `click_debounce_ms`, `ads_toggle`, `sprint_toggle`, `crouch_toggle`, `enabled`, `source`
) VALUES
(1, 1, 'System Recommended - Tremor Support', 0.65, 0.40, 0.70, 0.35, 80, 1, 1, 1, 1, 'system'),
(2, 2, 'Manual Baseline - Mobility Support', 0.35, 0.20, 0.15, 0.25, 40, 1, 1, 0, 1, 'manual')
ON DUPLICATE KEY UPDATE
  `user_id` = VALUES(`user_id`),
  `config_name` = VALUES(`config_name`),
  `mouse_smoothing` = VALUES(`mouse_smoothing`),
  `fine_aim_slowdown` = VALUES(`fine_aim_slowdown`),
  `tremor_filter` = VALUES(`tremor_filter`),
  `overshoot_damping` = VALUES(`overshoot_damping`),
  `click_debounce_ms` = VALUES(`click_debounce_ms`),
  `ads_toggle` = VALUES(`ads_toggle`),
  `sprint_toggle` = VALUES(`sprint_toggle`),
  `crouch_toggle` = VALUES(`crouch_toggle`),
  `enabled` = VALUES(`enabled`),
  `source` = VALUES(`source`),
  `deleted` = 0;
