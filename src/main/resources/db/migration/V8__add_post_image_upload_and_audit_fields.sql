CREATE TABLE `forum_post_image_upload` (
  `id` BIGINT UNSIGNED NOT NULL COMMENT '雪花ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '上传用户ID',
  `image_url` VARCHAR(255) NOT NULL COMMENT '临时或正式图片URL',
  `object_key` VARCHAR(255) NOT NULL COMMENT 'OSS对象Key',
  `content_type` VARCHAR(64) NOT NULL COMMENT '文件MIME类型',
  `file_size` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '文件大小，单位字节',
  `width` INT UNSIGNED DEFAULT NULL COMMENT '图片宽度',
  `height` INT UNSIGNED DEFAULT NULL COMMENT '图片高度',
  `status` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0临时待绑定 1已绑定 2已删除',
  `bound_post_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '绑定的帖子ID',
  `expire_at` DATETIME DEFAULT NULL COMMENT '临时图片过期时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除 0否 1是',
  PRIMARY KEY (`id`),
  KEY `idx_forum_post_image_upload_user_status` (`user_id`, `status`, `created_at`),
  KEY `idx_forum_post_image_upload_expire` (`status`, `expire_at`),
  KEY `idx_forum_post_image_upload_post` (`bound_post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='帖子图片临时上传表';

ALTER TABLE `forum_post_image`
  ADD COLUMN `object_key` VARCHAR(255) DEFAULT NULL COMMENT 'OSS对象Key' AFTER `image_url`,
  ADD COLUMN `audit_reason` VARCHAR(255) DEFAULT NULL COMMENT '图片审核原因' AFTER `status`;
