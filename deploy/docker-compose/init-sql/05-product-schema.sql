SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS `mall_product`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `mall_product`;

CREATE TABLE IF NOT EXISTS `t_product`
(
    `id`                BIGINT UNSIGNED  NOT NULL COMMENT '商品ID，雪花算法生成',
    `product_no`        VARCHAR(32)      NOT NULL COMMENT '商品业务编码',
    `product_name`      VARCHAR(128)     NOT NULL COMMENT '商品名称',
    `category_id`       BIGINT UNSIGNED  NOT NULL COMMENT '叶子类目ID',
    `category_path`     VARCHAR(256)     NOT NULL COMMENT '类目路径快照',
    `brand_name`        VARCHAR(64)      NULL     COMMENT '品牌名称快照',
    `main_image`        VARCHAR(512)     NULL     COMMENT '商品主图URL',
    `description`       TEXT             NULL     COMMENT '商品描述',
    `status`            VARCHAR(16)      NOT NULL DEFAULT 'DRAFT' COMMENT '状态',
    `sort_weight`       INT              NOT NULL DEFAULT 0 COMMENT '排序权重',
    `version`           INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    `deleted`           TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at`        DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`        DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
    ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_product_no` (`product_no`),
    KEY `idx_category_status` (`category_id`, `status`, `deleted`),
    KEY `idx_status_weight` (`status`, `sort_weight` DESC, `created_at` DESC),
    KEY `idx_name_prefix` (`product_name`(32))
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
    ROW_FORMAT=DYNAMIC COMMENT='商品SPU主表';

CREATE TABLE IF NOT EXISTS `t_sku`
(
    `id`           BIGINT UNSIGNED  NOT NULL COMMENT 'SKU ID',
    `product_id`   BIGINT UNSIGNED  NOT NULL COMMENT '商品ID',
    `sku_code`     VARCHAR(64)      NOT NULL COMMENT 'SKU业务编码',
    `sku_name`     VARCHAR(128)     NOT NULL COMMENT 'SKU名称',
    `price`        DECIMAL(18,2)    NOT NULL DEFAULT 0.00 COMMENT '销售价',
    `market_price` DECIMAL(18,2)    NULL     COMMENT '市场价',
    `cost_price`   DECIMAL(18,2)    NULL     COMMENT '成本价',
    `stock`        INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '可售库存冗余',
    `sku_image`    VARCHAR(512)     NULL     COMMENT 'SKU图片',
    `attributes`   JSON             NULL     COMMENT '规格属性',
    `status`       VARCHAR(16)      NOT NULL DEFAULT 'DRAFT' COMMENT '状态',
    `version`      INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    `deleted`      TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at`   DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`   DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
    ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sku_code` (`sku_code`, `deleted`),
    KEY `idx_product_id` (`product_id`, `deleted`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
    ROW_FORMAT=DYNAMIC COMMENT='SKU表';

CREATE TABLE IF NOT EXISTS `t_category`
(
    `id`         BIGINT UNSIGNED  NOT NULL COMMENT '类目ID',
    `parent_id`  BIGINT UNSIGNED  NOT NULL DEFAULT 0 COMMENT '父类目ID',
    `name`       VARCHAR(64)      NOT NULL COMMENT '类目名称',
    `level`      TINYINT UNSIGNED NOT NULL COMMENT '层级',
    `path`       VARCHAR(256)     NOT NULL COMMENT '路径快照',
    `icon`       VARCHAR(512)     NULL     COMMENT '图标URL',
    `sort`       INT              NOT NULL DEFAULT 0 COMMENT '排序',
    `status`     TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态',
    `created_at` DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
    ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    KEY `idx_parent_status_sort` (`parent_id`, `status`, `sort`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
    ROW_FORMAT=DYNAMIC COMMENT='商品类目表';

CREATE TABLE IF NOT EXISTS `t_brand` (
    `id`         BIGINT UNSIGNED  NOT NULL COMMENT '品牌ID',
    `brand_name` VARCHAR(64)      NOT NULL COMMENT '品牌名称',
    `logo`       VARCHAR(512)     NULL     COMMENT '品牌Logo',
    `status`     TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态',
    `created_at` DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
    ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_brand_name` (`brand_name`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
    ROW_FORMAT=DYNAMIC COMMENT='品牌表';

CREATE TABLE IF NOT EXISTS `t_product_audit` (
    `id`              BIGINT UNSIGNED NOT NULL COMMENT '审计ID',
    `module`          VARCHAR(32)     NOT NULL COMMENT '模块',
    `action`          VARCHAR(32)     NOT NULL COMMENT '动作',
    `biz_id`          BIGINT UNSIGNED NULL     COMMENT '业务ID',
    `operator_id`     BIGINT UNSIGNED NOT NULL COMMENT '操作人ID',
    `operator_name`   VARCHAR(64)     NOT NULL COMMENT '操作人姓名',
    `request_params`  JSON            NULL     COMMENT '请求参数快照',
    `success`         TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '是否成功',
    `error_msg`       VARCHAR(512)    NULL     COMMENT '失败原因',
    `cost_ms`         INT UNSIGNED    NULL     COMMENT '耗时毫秒',
    `trace_id`        VARCHAR(64)     NULL     COMMENT '链路追踪ID',
    `created_at`      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    KEY `idx_biz_id` (`biz_id`, `created_at` DESC),
    KEY `idx_operator` (`operator_id`, `created_at` DESC)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
    ROW_FORMAT=DYNAMIC COMMENT='商品操作审计表';
