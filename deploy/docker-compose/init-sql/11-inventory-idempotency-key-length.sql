SET NAMES utf8mb4;

USE `mall_inventory`;

-- batchIdempotencyKey 最长 64，追加 "-" + skuId 后最长约 84。
-- 放宽流水幂等键列，避免批量手动调整写入时报 Data too long。
-- MODIFY 可重复执行；全新库的 07-inventory-schema.sql 已使用 VARCHAR(128)。
ALTER TABLE `t_inventory_flow`
    MODIFY COLUMN `idempotency_key` VARCHAR(128) NULL DEFAULT NULL
    COMMENT '幂等键，手动调整时必填，唯一索引防重复调整';
