SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS `mall_inventory`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `mall_inventory`;

-- 1. 库存主表
CREATE TABLE IF NOT EXISTS `t_inventory`
(
    `id`                  BIGINT UNSIGNED NOT NULL COMMENT '库存记录ID，雪花',
    `sku_id`              BIGINT UNSIGNED NOT NULL COMMENT 'SKU ID',
    `warehouse_id`        BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '仓库ID，0 表示默认仓',
    `available_stock`     INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '可售库存',
    `locked_stock`        INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '锁定库存',
    `sold_stock`          INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '已售库存',
    `low_stock_threshold` INT UNSIGNED    NULL     DEFAULT NULL COMMENT 'SKU级库存预警值，NULL 表示使用全局 mall.inventory.low-stock-threshold',
    `version`             INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `created_at`          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sku_warehouse` (`sku_id`, `warehouse_id`),
    KEY `idx_sku_id` (`sku_id`),
    KEY `idx_updated_at` (`updated_at`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
    ROW_FORMAT=DYNAMIC COMMENT='库存表，权威库存源';

-- 2. 库存流水表
CREATE TABLE IF NOT EXISTS `t_inventory_flow`
(
    `id`               BIGINT UNSIGNED NOT NULL COMMENT '流水ID，雪花',
    `inventory_id`     BIGINT UNSIGNED NOT NULL COMMENT '库存记录ID',
    `sku_id`           BIGINT UNSIGNED NOT NULL COMMENT 'SKU ID',
    `operation_type`   VARCHAR(16)     NOT NULL COMMENT '操作类型：INIT/LOCK/RELEASE/CONFIRM',
    `quantity`         INT UNSIGNED    NOT NULL COMMENT '变更数量',
    `order_id`         BIGINT UNSIGNED NULL     DEFAULT NULL COMMENT '关联订单ID',
    `reason`           VARCHAR(256)    NULL     DEFAULT NULL COMMENT '操作原因，手动调整时必填',
    `operator_id`      BIGINT UNSIGNED NULL     DEFAULT NULL COMMENT '操作人ID，手动调整时必填',
    `idempotency_key`  VARCHAR(128)    NULL     DEFAULT NULL COMMENT '幂等键，手动调整时必填，唯一索引防重复调整',
    `trace_id`         VARCHAR(64)     NULL     DEFAULT NULL COMMENT '链路追踪ID',
    `created_at`       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    KEY `idx_sku_time` (`sku_id`, `created_at` DESC),
    UNIQUE KEY `uk_order_inventory_operation` (`order_id`, `inventory_id`, `operation_type`),
    KEY `idx_operation_time` (`operation_type`, `created_at` DESC),
    UNIQUE KEY `uk_idempotency_key` (`idempotency_key`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
    ROW_FORMAT=DYNAMIC COMMENT='库存流水表';