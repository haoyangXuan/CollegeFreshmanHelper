CREATE TABLE `system_feature_switch` (
  `feature_key` VARCHAR(64) NOT NULL COMMENT '功能标识',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '1开启 0关闭',
  `close_message` VARCHAR(255) DEFAULT NULL COMMENT '关闭提示语',
  `updated_by_admin_id` BIGINT DEFAULT NULL COMMENT '最后操作管理员 ID',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`feature_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统功能开关表';

INSERT INTO `system_feature_switch` (`feature_key`, `enabled`, `close_message`)
VALUES
  ('forum', 1, '论坛交流当前已关闭，请稍后再试'),
  ('assistant', 1, '智能问答当前已关闭，请稍后再试');
