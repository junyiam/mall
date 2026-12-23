CREATE
DATABASE IF NOT EXISTS `mall_product_db`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE
`mall_product_db`;

CREATE TABLE `t_product`
(
    `id`            BIGINT UNSIGNED  NOT NULL COMMENT '商品ID，雪花算法生成，19位',
    `product_no`    VARCHAR(32)  NOT NULL COMMENT '商品业务编码，形如 P20261210000001，全局唯一',
    `product_name`  VARCHAR(128) NOT NULL COMMENT '商品名称',
    `category_id`   BIGINT UNSIGNED  NOT NULL COMMENT '叶子类目ID',
    `category_path` VARCHAR(256) NOT NULL COMMENT '类目路径快照，如 1/11/111',
    `brand_id`      BIGINT UNSIGNED  NULL     DEFAULT NULL COMMENT '品牌ID',
    `brand_name`    VARCHAR(64) NULL     DEFAULT NULL COMMENT '品牌名称快照',
    `main_image`    VARCHAR(512) NULL     DEFAULT NULL COMMENT '商品主图URL',
    `description`   TEXT NULL     COMMENT '商品描述（富文本）',
    `status`        VARCHAR(16)  NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT/ON_SHELF/OFF_SHELF/DELETED',
    `sort_weight`   INT          NOT NULL DEFAULT 0 COMMENT '排序权重，越大越靠前',
    `version`       INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `deleted`       TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
    `created_by`    BIGINT UNSIGNED  NULL     COMMENT '创建人ID（后台运营）',
    `updated_by`    BIGINT UNSIGNED  NULL     COMMENT '最后修改人ID',
    `created_at`    DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at`    DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                      ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_product_no` (`product_no`),
    KEY             `idx_category_status` (`category_id`, `status`, `deleted`),
    KEY             `idx_status_weight` (`status`, `sort_weight` DESC, `created_at` DESC),
    KEY             `idx_name_prefix` (`product_name`(32)),
    KEY             `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='商品SPU主表';

CREATE TABLE `t_sku`
(
    `id`           BIGINT UNSIGNED  NOT NULL COMMENT 'SKU ID，雪花算法生成',
    `product_id`   BIGINT UNSIGNED  NOT NULL COMMENT '所属商品ID，分片键',
    `sku_code`     VARCHAR(64)    NOT NULL COMMENT 'SKU业务编码，全局唯一，如 IP15P-256-BLK',
    `sku_name`     VARCHAR(128)   NOT NULL COMMENT 'SKU名称，如 iPhone 15 Pro 黑色 256G',
    `price`        DECIMAL(18, 2) NOT NULL DEFAULT 0.00 COMMENT '销售价',
    `market_price` DECIMAL(18, 2) NULL     DEFAULT NULL COMMENT '市场价/划线价',
    `cost_price`   DECIMAL(18, 2) NULL     DEFAULT NULL COMMENT '成本价，仅后台可见',
    `stock`        INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '可售库存冗余，权威库存在inventory-service',
    `sku_image`    VARCHAR(512) NULL     DEFAULT NULL COMMENT 'SKU图片URL',
    `attributes`   JSON NULL     COMMENT '规格属性快照，如 {"颜色":"黑","尺码":"L"}',
    `status`       VARCHAR(16)    NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT/ON_SHELF/OFF_SHELF',
    `version`      INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `deleted`      TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at`   DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at`   DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                  ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sku_code` (`sku_code`, `deleted`),
    KEY            `idx_product_id` (`product_id`, `deleted`),
    KEY            `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='SKU表';

CREATE TABLE `t_category`
(
    `id`         BIGINT UNSIGNED  NOT NULL COMMENT '类目ID',
    `parent_id`  BIGINT UNSIGNED  NOT NULL DEFAULT 0 COMMENT '父类目ID，0为根',
    `name`       VARCHAR(64)  NOT NULL COMMENT '类目名称',
    `level`      TINYINT UNSIGNED NOT NULL COMMENT '层级：1/2/3',
    `path`       VARCHAR(256) NOT NULL COMMENT '路径快照，如 1/11/111',
    `icon`       VARCHAR(512) NULL     COMMENT '类目图标URL',
    `sort`       INT          NOT NULL DEFAULT 0 COMMENT '同级排序值',
    `status`     TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
    `created_at` DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY          `idx_parent_status_sort` (`parent_id`, `status`, `sort`),
    KEY          `idx_path` (`path`(64))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='商品类目表（广播表）';

CREATE TABLE `t_brand`
(
    `id`         BIGINT UNSIGNED  NOT NULL COMMENT '品牌ID',
    `brand_name` VARCHAR(64) NOT NULL COMMENT '品牌名称',
    `logo`       VARCHAR(512) NULL     COMMENT '品牌Logo URL',
    `status`     TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
    `created_at` DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_brand_name` (`brand_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='品牌表（广播表）';

CREATE TABLE `t_product_audit`
(
    `id`              BIGINT UNSIGNED NOT NULL COMMENT '审计ID，雪花',
    `module`          VARCHAR(32) NOT NULL COMMENT '模块：PRODUCT',
    `action`          VARCHAR(32) NOT NULL COMMENT '动作：CREATE/UPDATE/DELETE/PUBLISH',
    `biz_id`          BIGINT UNSIGNED NULL     COMMENT '业务ID（商品ID）',
    `operator_id`     BIGINT UNSIGNED NOT NULL COMMENT '操作人ID',
    `operator_name`   VARCHAR(64) NOT NULL COMMENT '操作人姓名',
    `request_params`  JSON NULL     COMMENT '请求参数快照',
    `before_snapshot` JSON NULL     COMMENT '变更前快照（UPDATE时）',
    `after_snapshot`  JSON NULL     COMMENT '变更后快照',
    `success`         TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '是否成功',
    `error_msg`       VARCHAR(512) NULL     COMMENT '失败原因',
    `cost_ms`         INT UNSIGNED    NULL     COMMENT '耗时毫秒',
    `trace_id`        VARCHAR(64) NULL     COMMENT '链路追踪ID',
    `created_at`      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY               `idx_biz_id` (`biz_id`, `created_at` DESC),
    KEY               `idx_operator` (`operator_id`, `created_at` DESC),
    KEY               `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='商品操作审计表';