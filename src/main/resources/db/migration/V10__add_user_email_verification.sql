ALTER TABLE `sys_user`
  ADD COLUMN `email` VARCHAR(128) DEFAULT NULL COMMENT '邮箱地址' AFTER `username`,
  ADD COLUMN `email_verified` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '邮箱是否已验证 0否 1是' AFTER `email`,
  ADD UNIQUE KEY `uk_sys_user_email` (`email`);
