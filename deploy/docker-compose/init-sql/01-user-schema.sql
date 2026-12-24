SET NAMES utf8mb4;

CREATE
DATABASE IF NOT EXISTS `mall_user`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `mall_user`;

-- ------------------------------------ 前端用户相关表 -----------------------------------------------------

CREATE TABLE IF NOT EXISTS `t_customer`
(
    `id`              BIGINT UNSIGNED  NOT NULL COMMENT '消费者ID，雪花算法生成',
    `customer_no`     VARCHAR(32) NOT NULL COMMENT '会员号，对外展示，如 M20261213000001',
    `phone`           VARCHAR(20) NOT NULL COMMENT '手机号，登录主标识',
    `email`           VARCHAR(128) NULL     DEFAULT NULL COMMENT '邮箱',
    `password`        VARCHAR(128) NULL     DEFAULT NULL COMMENT 'BCrypt 哈希，短信登录用户可为空',
    `nickname`        VARCHAR(64) NULL     DEFAULT NULL COMMENT '昵称',
    `avatar`          VARCHAR(512) NULL     DEFAULT NULL COMMENT '头像URL',
    `gender`          TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '性别：0未知 1男 2女',
    `birthday`        DATE NULL     DEFAULT NULL COMMENT '生日',
    `status`          TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用 2注销',
    `register_source` VARCHAR(16) NOT NULL DEFAULT 'APP' COMMENT '注册来源：APP/WEB/H5/MINI_PROGRAM',
    `register_ip`     VARCHAR(64) NULL     DEFAULT NULL COMMENT '注册IP',
    `last_login_at`   DATETIME(3)      NULL     DEFAULT NULL COMMENT '最后登录时间',
    `last_login_ip`   VARCHAR(64) NULL     DEFAULT NULL COMMENT '最后登录IP',
    `version`         INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `deleted`         TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at`      DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '注册时间',
    `updated_at`      DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                     ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_customer_no` (`customer_no`),
    UNIQUE KEY `uk_phone` (`phone`, `deleted`),
    UNIQUE KEY `uk_email` (`email`, `deleted`),
    KEY               `idx_nickname` (`nickname`),
    KEY               `idx_status_created` (`status`, `created_at` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='C端消费者表';

CREATE TABLE IF NOT EXISTS `t_customer_social`
(
    `id`          BIGINT UNSIGNED NOT NULL COMMENT '主键，雪花',
    `customer_id` BIGINT UNSIGNED NOT NULL COMMENT '消费者ID',
    `provider`    VARCHAR(16)  NOT NULL COMMENT '平台：WECHAT_MINI/WECHAT_APP/ALIPAY/APPLE',
    `open_id`     VARCHAR(128) NOT NULL COMMENT '平台内唯一标识',
    `union_id`    VARCHAR(128) NULL     DEFAULT NULL COMMENT '跨应用统一标识（微信）',
    `nickname`    VARCHAR(64) NULL     DEFAULT NULL COMMENT '平台昵称快照',
    `avatar`      VARCHAR(512) NULL     DEFAULT NULL COMMENT '平台头像快照',
    `created_at`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_provider_openid` (`provider`, `open_id`),
    KEY           `idx_customer_id` (`customer_id`),
    KEY           `idx_union_id` (`union_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='C端第三方登录绑定表';

CREATE TABLE IF NOT EXISTS `t_customer_address`
(
    `id`             BIGINT UNSIGNED  NOT NULL COMMENT '地址ID，雪花',
    `customer_id`    BIGINT UNSIGNED  NOT NULL COMMENT '消费者ID',
    `receiver_name`  VARCHAR(64)  NOT NULL COMMENT '收件人姓名',
    `receiver_phone` VARCHAR(20)  NOT NULL COMMENT '收件人手机号',
    `province`       VARCHAR(32)  NOT NULL COMMENT '省',
    `city`           VARCHAR(32)  NOT NULL COMMENT '市',
    `district`       VARCHAR(32)  NOT NULL COMMENT '区/县',
    `detail`         VARCHAR(256) NOT NULL COMMENT '详细地址',
    `postal_code`    VARCHAR(10) NULL     DEFAULT NULL COMMENT '邮编',
    `tag`            VARCHAR(16) NULL     DEFAULT NULL COMMENT '标签：家/公司/学校',
    `is_default`     TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否默认：1是 0否',
    `deleted`        TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at`     DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`     DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                    ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    KEY              `idx_customer_default` (`customer_id`, `is_default` DESC, `created_at` DESC),
    KEY              `idx_customer_created` (`customer_id`, `created_at` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='C端收货地址表';

-- ------------------------------------ 后台管理员相关表 ---------------------------------------------------

CREATE TABLE IF NOT EXISTS `t_admin_user`
(
    `id`            BIGINT UNSIGNED  NOT NULL COMMENT '管理员ID，雪花',
    `username`      VARCHAR(64)  NOT NULL COMMENT '登录名',
    `password`      VARCHAR(128) NOT NULL COMMENT 'BCrypt 哈希，禁止为空',
    `real_name`     VARCHAR(64)  NOT NULL COMMENT '真实姓名，审计必需',
    `employee_no`   VARCHAR(32) NULL     DEFAULT NULL COMMENT '工号',
    `department`    VARCHAR(64) NULL     DEFAULT NULL COMMENT '部门',
    `phone`         VARCHAR(20) NULL     DEFAULT NULL COMMENT '手机号',
    `email`         VARCHAR(128) NULL     DEFAULT NULL COMMENT '邮箱',
    `mfa_secret`    VARCHAR(128) NULL     DEFAULT NULL COMMENT 'MFA 密钥，NULL 表示未启用',
    `status`        TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
    `failed_count`  INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '连续登录失败次数',
    `locked_until`  DATETIME(3)      NULL     DEFAULT NULL COMMENT '锁定截止时间',
    `last_login_at` DATETIME(3)      NULL     DEFAULT NULL COMMENT '最后登录时间',
    `last_login_ip` VARCHAR(64) NULL     DEFAULT NULL COMMENT '最后登录IP',
    `version`       INT UNSIGNED     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `deleted`       TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at`    DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`    DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                   ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`, `deleted`),
    KEY             `idx_status_created` (`status`, `created_at` DESC),
    KEY             `idx_locked_until` (`locked_until`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='后台管理员表';

CREATE TABLE IF NOT EXISTS `t_admin_role`
(
    `id`          BIGINT UNSIGNED  NOT NULL COMMENT '角色ID，雪花',
    `role_code`   VARCHAR(64) NOT NULL COMMENT '角色编码，如 SUPER_ADMIN、PRODUCT_OPERATOR',
    `role_name`   VARCHAR(64) NOT NULL COMMENT '角色名称',
    `description` VARCHAR(256) NULL     DEFAULT NULL COMMENT '角色描述',
    `status`      TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
    `deleted`     TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at`  DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`  DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                 ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_code` (`role_code`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='后台角色表';

CREATE TABLE IF NOT EXISTS `t_admin_permission`
(
    `id`              BIGINT UNSIGNED  NOT NULL COMMENT '权限ID，雪花',
    `permission_code` VARCHAR(64) NOT NULL COMMENT '权限点，如 product:CREATE',
    `permission_name` VARCHAR(64) NOT NULL COMMENT '权限名称',
    `module`          VARCHAR(32) NOT NULL COMMENT '所属模块：product/order/user',
    `description`     VARCHAR(256) NULL     DEFAULT NULL COMMENT '权限描述',
    `status`          TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
    `created_at`      DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`      DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                     ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_permission_code` (`permission_code`),
    KEY               `idx_module_status` (`module`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='后台权限点表';

CREATE TABLE IF NOT EXISTS `t_admin_user_role`
(
    `id`         BIGINT UNSIGNED NOT NULL COMMENT '主键，雪花',
    `admin_id`   BIGINT UNSIGNED NOT NULL COMMENT '管理员ID',
    `role_id`    BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
    `created_at` DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_admin_role` (`admin_id`, `role_id`),
    KEY          `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='管理员角色关联表';

CREATE TABLE IF NOT EXISTS `t_admin_role_permission`
(
    `id`            BIGINT UNSIGNED NOT NULL COMMENT '主键，雪花',
    `role_id`       BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
    `permission_id` BIGINT UNSIGNED NOT NULL COMMENT '权限ID',
    `created_at`    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_perm` (`role_id`, `permission_id`),
    KEY             `idx_permission_id` (`permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='角色权限关联表';

