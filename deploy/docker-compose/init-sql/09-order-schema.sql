CREATE
DATABASE IF NOT EXISTS `mall_order`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `mall_order`;

-- 订单主表：按 user_id 分片，当前单库
CREATE TABLE IF NOT EXISTS `t_order`
(
    `id`                BIGINT UNSIGNED  NOT NULL COMMENT '订单ID，雪花',
    `order_no`          VARCHAR(32)    NOT NULL COMMENT '订单号，22位纯数字',
    `user_id`           BIGINT UNSIGNED  NOT NULL COMMENT '用户ID（分片键）',
    `idempotency_key`   VARCHAR(64)    NOT NULL COMMENT '幂等键',

    `status`            VARCHAR(16)    NOT NULL COMMENT '状态：PENDING_PAYMENT/PAID/FULFILLING/COMPLETED/CANCELLED',
    `total_amount`      DECIMAL(18, 2) NOT NULL DEFAULT 0.00 COMMENT '商品总额',
    `discount_amount`   DECIMAL(18, 2) NOT NULL DEFAULT 0.00 COMMENT '优惠金额',
    `freight_amount`    DECIMAL(18, 2) NOT NULL DEFAULT 0.00 COMMENT '运费',
    `pay_amount`        DECIMAL(18, 2) NOT NULL DEFAULT 0.00 COMMENT '应付金额',

    `receiver_name`     VARCHAR(64)    NOT NULL COMMENT '收件人姓名（快照）',
    `receiver_phone`    VARCHAR(20)    NOT NULL COMMENT '收件人手机号（快照）',
    `receiver_province` VARCHAR(32)    NOT NULL,
    `receiver_city`     VARCHAR(32)    NOT NULL,
    `receiver_district` VARCHAR(32)    NOT NULL,
    `receiver_detail`   VARCHAR(256)   NOT NULL,
    `remark`            VARCHAR(256) NULL     DEFAULT NULL,

    `pay_deadline`      DATETIME(3)      NOT NULL COMMENT '支付截止时间',
    `paid_at`           DATETIME(3)      NULL     DEFAULT NULL,
    `cancelled_at`      DATETIME(3)      NULL     DEFAULT NULL,
    `cancel_reason`     VARCHAR(128) NULL     DEFAULT NULL,
    `finished_at`       DATETIME(3)      NULL     DEFAULT NULL,

    `version`           INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `deleted`           TINYINT UNSIGNED NOT NULL DEFAULT 0,
    `created_at`        DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`        DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                      ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_idem` (`user_id`, `idempotency_key`),
    UNIQUE KEY `uk_user_order_no` (`user_id`, `order_no`),
    KEY                 `idx_user_created` (`user_id`, `created_at` DESC),
    KEY                 `idx_user_status_created` (`user_id`, `status`, `created_at` DESC),
    KEY                 `idx_pay_deadline` (`pay_deadline`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='订单主表';

-- 订单明细表：与主表同 user_id 分片
CREATE TABLE IF NOT EXISTS `t_order_item`
(
    `id`             BIGINT UNSIGNED  NOT NULL COMMENT '明细ID，雪花',
    `order_id`       BIGINT UNSIGNED  NOT NULL COMMENT '订单ID',
    `order_no`       VARCHAR(32)    NOT NULL COMMENT '订单号（冗余）',
    `user_id`        BIGINT UNSIGNED  NOT NULL COMMENT '用户ID（分片键）',

    `sku_id`         BIGINT UNSIGNED  NOT NULL,
    `sku_name`       VARCHAR(128)   NOT NULL COMMENT 'SKU名称（快照）',
    `sku_image`      VARCHAR(512) NULL     COMMENT 'SKU图片（快照）',
    `sku_attributes` JSON NULL     COMMENT '规格属性快照',
    `unit_price`     DECIMAL(18, 2) NOT NULL COMMENT '下单时单价（快照）',
    `quantity`       INT UNSIGNED     NOT NULL,
    `subtotal`       DECIMAL(18, 2) NOT NULL COMMENT '小计 = unit_price × quantity',

    `created_at`     DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`     DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                   ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    KEY              `idx_user_order_id` (`user_id`, `order_id`),
    KEY              `idx_user_order_no` (`user_id`, `order_no`),
    KEY              `idx_sku_id` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='订单明细表';

-- 订单操作流水：状态变更审计，幂等兜底
CREATE TABLE IF NOT EXISTS `t_order_flow`
(
    `id`              BIGINT UNSIGNED NOT NULL COMMENT '流水ID，雪花',
    `order_id`        BIGINT UNSIGNED NOT NULL,
    `order_no`        VARCHAR(32) NOT NULL,
    `operation_type`  VARCHAR(32) NOT NULL COMMENT 'CREATE/CANCEL/PAY/FULFILL/COMPLETE',
    `from_status`     VARCHAR(16) NULL,
    `to_status`       VARCHAR(16) NOT NULL,
    `idempotency_key` VARCHAR(64) NULL COMMENT '幂等键（PAY/CANCEL 用）',
    `operator_id`     BIGINT UNSIGNED NULL COMMENT '操作人，用户/系统',
    `reason`          VARCHAR(256) NULL,
    `trace_id`        VARCHAR(64) NULL,
    `created_at`      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_operation_idem` (`order_id`, `operation_type`, `idempotency_key`),
    KEY               `idx_order_time` (`order_id`, `created_at` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='订单操作流水表';
