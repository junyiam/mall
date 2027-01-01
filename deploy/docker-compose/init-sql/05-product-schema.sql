-- =====================================================================
-- mall_product 数据库（生产级）
-- 字符集：utf8mb4 / utf8mb4_0900_ai_ci
-- 时间：DATETIME(3)
-- 主键：BIGINT UNSIGNED 雪花 ID
-- =====================================================================
CREATE DATABASE IF NOT EXISTS `mall_product`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE `mall_product`;

-- =====================================================================
-- 一、Product 聚合根（保持不变）
-- =====================================================================

CREATE TABLE IF NOT EXISTS `t_product`
(
    `id`            BIGINT UNSIGNED  NOT NULL COMMENT '商品ID，雪花算法生成，19位',
    `product_no`    VARCHAR(32)      NOT NULL COMMENT '商品业务编码，形如 P20261210000001，全局唯一',
    `product_name`  VARCHAR(128)     NOT NULL COMMENT '商品名称',
    `category_id`   BIGINT UNSIGNED  NOT NULL COMMENT '叶子类目ID',
    `category_path` VARCHAR(256)     NOT NULL COMMENT '类目路径快照，如 1/11/111',
    `brand_id`      BIGINT UNSIGNED  NULL     DEFAULT NULL COMMENT '品牌ID',
    `brand_name`    VARCHAR(64)      NULL     DEFAULT NULL COMMENT '品牌名称快照',
    `main_image`    VARCHAR(512)     NULL     DEFAULT NULL COMMENT '商品主图URL',
    `description`   TEXT             NULL     COMMENT '商品描述（富文本）',
    `status`        VARCHAR(16)      NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT/ON_SHELF/OFF_SHELF/DELETED',
    `sort_weight`   INT              NOT NULL DEFAULT 0 COMMENT '排序权重，越大越靠前',
    `version`       INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `deleted`       TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
    `created_by`    BIGINT UNSIGNED  NULL     COMMENT '创建人ID（后台运营）',
    `updated_by`    BIGINT UNSIGNED  NULL     COMMENT '最后修改人ID',
    `created_at`    DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at`    DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                     ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_product_no` (`product_no`),
    KEY `idx_category_status` (`category_id`, `status`, `deleted`),
    KEY `idx_status_weight` (`status`, `sort_weight` DESC, `created_at` DESC),
    KEY `idx_name_prefix` (`product_name`(32)),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='商品SPU主表';

CREATE TABLE IF NOT EXISTS `t_sku`
(
    `id`           BIGINT UNSIGNED  NOT NULL COMMENT 'SKU ID，雪花算法生成',
    `product_id`   BIGINT UNSIGNED  NOT NULL COMMENT '所属商品ID，分片键',
    `sku_code`     VARCHAR(64)      NOT NULL COMMENT 'SKU业务编码，全局唯一，如 IP15P-256-BLK',
    `sku_name`     VARCHAR(128)     NOT NULL COMMENT 'SKU名称，如 iPhone 15 Pro 黑色 256G',
    `price`        DECIMAL(18, 2)   NOT NULL DEFAULT 0.00 COMMENT '销售价',
    `market_price` DECIMAL(18, 2)   NULL     DEFAULT NULL COMMENT '市场价/划线价',
    `cost_price`   DECIMAL(18, 2)   NULL     DEFAULT NULL COMMENT '成本价，仅后台可见',
    `stock`        INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '可售库存冗余，权威库存在inventory-service',
    `sku_image`    VARCHAR(512)     NULL     DEFAULT NULL COMMENT 'SKU图片URL',
    `attributes`   JSON             NULL     COMMENT '规格属性快照，如 {"颜色":"黑","尺码":"L"}',
    `status`       VARCHAR(16)      NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT/ON_SHELF/OFF_SHELF',
    `version`      INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `deleted`      TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at`   DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at`   DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                    ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sku_code` (`sku_code`, `deleted`),
    KEY `idx_product_id` (`product_id`, `deleted`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='SKU表';

CREATE TABLE IF NOT EXISTS `t_category`
(
    `id`         BIGINT UNSIGNED  NOT NULL COMMENT '类目ID',
    `parent_id`  BIGINT UNSIGNED  NOT NULL DEFAULT 0 COMMENT '父类目ID，0为根',
    `name`       VARCHAR(64)      NOT NULL COMMENT '类目名称',
    `level`      TINYINT UNSIGNED NOT NULL COMMENT '层级：1/2/3',
    `path`       VARCHAR(256)     NOT NULL COMMENT '路径快照，如 1/11/111',
    `icon`       VARCHAR(512)     NULL     COMMENT '类目图标URL',
    `sort`       INT              NOT NULL DEFAULT 0 COMMENT '同级排序值，越大越靠前',
    `status`     TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
    `created_at` DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                  ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_parent_status_sort` (`parent_id`, `status`, `sort`),
    KEY `idx_path` (`path`(64))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='商品类目表（广播表）';

CREATE TABLE IF NOT EXISTS `t_brand`
(
    `id`         BIGINT UNSIGNED  NOT NULL COMMENT '品牌ID',
    `brand_name` VARCHAR(64)      NOT NULL COMMENT '品牌名称',
    `logo`       VARCHAR(512)     NULL     COMMENT '品牌Logo URL',
    `status`     TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
    `created_at` DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                  ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_brand_name` (`brand_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='品牌表（广播表）';

CREATE TABLE IF NOT EXISTS `t_product_audit`
(
    `id`              BIGINT UNSIGNED  NOT NULL COMMENT '审计ID，雪花',
    `module`          VARCHAR(32)      NOT NULL COMMENT '模块：PRODUCT',
    `action`          VARCHAR(32)      NOT NULL COMMENT '动作：CREATE/UPDATE/DELETE/PUBLISH',
    `biz_id`          BIGINT UNSIGNED  NULL     COMMENT '业务ID（商品ID）',
    `operator_id`     BIGINT UNSIGNED  NOT NULL COMMENT '操作人ID',
    `operator_name`   VARCHAR(64)      NOT NULL COMMENT '操作人姓名',
    `request_params`  JSON             NULL     COMMENT '请求参数快照',
    `before_snapshot` JSON             NULL     COMMENT '变更前快照（UPDATE时）',
    `after_snapshot`  JSON             NULL     COMMENT '变更后快照',
    `success`         TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '是否成功',
    `error_msg`       VARCHAR(512)     NULL     COMMENT '失败原因',
    `cost_ms`         INT UNSIGNED     NULL     COMMENT '耗时毫秒',
    `trace_id`        VARCHAR(64)      NULL     COMMENT '链路追踪ID',
    `created_at`      DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_biz_id` (`biz_id`, `created_at` DESC),
    KEY `idx_operator` (`operator_id`, `created_at` DESC),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='商品操作审计表';

-- =====================================================================
-- 二、SpecTemplate 聚合根（补乐观锁 + 并发唯一索引）
-- =====================================================================

-- 聚合主表：乐观锁载体，一个分类一行
CREATE TABLE IF NOT EXISTS `t_spec_template`
(
    `category_id` BIGINT UNSIGNED  NOT NULL COMMENT '分类ID，SpecTemplate 聚合根身份',
    `version`     INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '聚合级乐观锁版本号',
    `created_at`  DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at`  DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                   ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='分类规格模板聚合主表（乐观锁载体）';

-- 规格参数组：聚合内实体
CREATE TABLE IF NOT EXISTS `t_spec_group`
(
    `id`          BIGINT UNSIGNED NOT NULL COMMENT '组ID，雪花',
    `category_id` BIGINT UNSIGNED NOT NULL COMMENT '绑定的叶子分类ID',
    `group_name`  VARCHAR(64)     NOT NULL COMMENT '组名，如"显示参数"',
    `sort`        INT             NOT NULL DEFAULT 0 COMMENT '组排序，越大越靠前',
    `created_at`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                  ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_category_group_name` (`category_id`, `group_name`),
    KEY `idx_category_sort` (`category_id`, `sort` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='规格参数组（分类模板）';

-- 规格参数：聚合内实体
CREATE TABLE IF NOT EXISTS `t_spec_param`
(
    `id`            BIGINT UNSIGNED  NOT NULL COMMENT '参数ID，雪花',
    `group_id`      BIGINT UNSIGNED  NOT NULL COMMENT '所属规格组ID',
    `category_id`   BIGINT UNSIGNED  NOT NULL COMMENT '冗余分类ID，按分类查全部参数',
    `param_name`    VARCHAR(64)      NOT NULL COMMENT '参数名，如"屏幕尺寸"',
    `is_spec`       TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0=商品参数 1=规格',
    `is_searchable` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否进入前台筛选',
    `is_required`   TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '创建商品时是否必填',
    `value_type`    VARCHAR(16)      NOT NULL DEFAULT 'TEXT' COMMENT 'TEXT/NUMBER/ENUM',
    `options`       JSON             NULL     COMMENT 'ENUM类型的可选值列表',
    `sort`          INT              NOT NULL DEFAULT 0 COMMENT '参数排序，越大越靠前',
    `created_at`    DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`    DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                     ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_group_param_name` (`group_id`, `param_name`),
    KEY `idx_group_sort` (`group_id`, `sort` DESC),
    KEY `idx_category_spec` (`category_id`, `is_spec`),
    KEY `idx_category_searchable` (`category_id`, `is_searchable`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='规格参数定义（模板元数据）';

-- =====================================================================
-- 三、实例层（保持不变）
-- =====================================================================

-- SPU 商品参数值
CREATE TABLE IF NOT EXISTS `t_spu_attr_value`
(
    `spu_id`      BIGINT UNSIGNED NOT NULL COMMENT 'SPU ID',
    `category_id` BIGINT UNSIGNED NOT NULL COMMENT '冗余分类ID，按分类筛选',
    `attrs`       JSON            NOT NULL COMMENT '商品参数键值对，{"paramId":"value"}',
    `created_at`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                  ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`spu_id`),
    KEY `idx_category` (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='SPU商品参数值';

-- SKU 规格组合值
CREATE TABLE IF NOT EXISTS `t_sku_spec_value`
(
    `sku_id`      BIGINT UNSIGNED NOT NULL COMMENT 'SKU ID',
    `spu_id`      BIGINT UNSIGNED NOT NULL COMMENT '冗余SPU ID',
    `spec_values` JSON            NOT NULL COMMENT '规格值键值对，{"paramId":"value"}',
    `spec_str`    VARCHAR(512)    NOT NULL COMMENT '规格值有序拼接串，唯一性校验用',
    `created_at`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                  ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`sku_id`),
    UNIQUE KEY `uk_spu_spec_str` (`spu_id`, `spec_str`),
    KEY `idx_spu` (`spu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='SKU规格组合值';

-- SPU 可搜索属性展开表
CREATE TABLE IF NOT EXISTS `t_spu_search_attr`
(
    `id`          BIGINT UNSIGNED NOT NULL COMMENT '主键，雪花',
    `spu_id`      BIGINT UNSIGNED NOT NULL,
    `category_id` BIGINT UNSIGNED NOT NULL,
    `param_id`    BIGINT UNSIGNED NOT NULL COMMENT '关联 t_spec_param.id',
    `param_value` VARCHAR(128)    NOT NULL COMMENT '参数值（从JSON展开）',
    PRIMARY KEY (`id`),
    KEY `idx_category_param_value` (`category_id`, `param_id`, `param_value`),
    KEY `idx_spu` (`spu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='SPU可搜索属性展开表';