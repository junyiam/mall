SET NAMES utf8mb4;

USE `mall_user`;

-- 存量库补库存调整权限；新库的 02-user-data.sql 已包含，重复执行无副作用。
INSERT IGNORE INTO `t_admin_permission`
    (`id`, `permission_code`, `permission_name`, `module`)
VALUES (16, 'inventory:ADJUST', '调整库存', 'inventory');

-- 超级管理员与仓储管理员授权。固定主键仅用于幂等插入；
-- 若角色已拥有该权限（唯一键 uk_role_perm），INSERT IGNORE 会跳过。
INSERT IGNORE INTO `t_admin_role_permission` (`id`, `role_id`, `permission_id`)
SELECT 91016, 1, `id`
FROM `t_admin_permission`
WHERE `permission_code` = 'inventory:ADJUST';

INSERT IGNORE INTO `t_admin_role_permission` (`id`, `role_id`, `permission_id`)
SELECT 95016, 5, `id`
FROM `t_admin_permission`
WHERE `permission_code` = 'inventory:ADJUST';
