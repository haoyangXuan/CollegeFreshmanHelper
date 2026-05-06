-- 为历史管理员账号补齐邮箱登录标识。
-- 规则：
-- 1. 已有 email 的账号保持不动。
-- 2. username 本身像邮箱时，直接回填为 email。
-- 3. role >= 8 的管理员历史账号若无 email，则回填为 <username>@admin.local。
-- 4. 管理员回填后标记为已验证，便于直接登录后台。

UPDATE `sys_user`
SET
  `email` = LOWER(`username`),
  `email_verified` = 1,
  `updated_at` = NOW()
WHERE `email` IS NULL
  AND `username` LIKE '%@%'
  AND NOT EXISTS (
    SELECT 1
    FROM (
      SELECT `id`, LOWER(`email`) AS normalized_email
      FROM `sys_user`
      WHERE `email` IS NOT NULL
    ) existing_email
    WHERE existing_email.normalized_email = LOWER(`sys_user`.`username`)
      AND existing_email.id <> `sys_user`.`id`
  );

UPDATE `sys_user`
SET
  `email` = LOWER(CONCAT(`username`, '@admin.local')),
  `email_verified` = 1,
  `updated_at` = NOW()
WHERE `email` IS NULL
  AND `role` >= 8
  AND `username` NOT LIKE '%@%'
  AND NOT EXISTS (
    SELECT 1
    FROM (
      SELECT `id`, LOWER(`email`) AS normalized_email
      FROM `sys_user`
      WHERE `email` IS NOT NULL
    ) existing_email
    WHERE existing_email.normalized_email = LOWER(CONCAT(`sys_user`.`username`, '@admin.local'))
      AND existing_email.id <> `sys_user`.`id`
  );
