SET NAMES utf8mb4;

USE `mall_inventory`;

-- 已导入旧版 07 脚本的存量库补唯一约束；全新库的 07 已包含该索引，此处跳过。
-- 若历史流水已存在重复订单操作，ALTER 会失败，需先人工核对并处理重复流水。
SET @index_exists = (
    SELECT COUNT(1)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 't_inventory_flow'
      AND index_name = 'uk_order_inventory_operation'
);

SET @ddl = IF(
    @index_exists = 0,
    'ALTER TABLE `t_inventory_flow` ADD UNIQUE KEY `uk_order_inventory_operation` (`order_id`, `inventory_id`, `operation_type`)',
    'SELECT 1'
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
