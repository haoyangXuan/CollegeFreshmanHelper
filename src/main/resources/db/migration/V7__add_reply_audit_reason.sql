ALTER TABLE `forum_reply`
  ADD COLUMN `audit_reason` VARCHAR(255) DEFAULT NULL COMMENT '审核驳回或待复核原因' AFTER `visibility`;
