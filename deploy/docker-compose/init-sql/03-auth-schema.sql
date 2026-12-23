CREATE
DATABASE IF NOT EXISTS `mall_auth`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `mall_auth`;

CREATE TABLE `t_admin_login_log`
(
    `id`          BIGINT UNSIGNED  NOT NULL COMMENT '日志ID，雪花',
    `admin_id`    BIGINT UNSIGNED  NULL     DEFAULT NULL COMMENT '管理员ID，失败时可能为空',
    `username`    VARCHAR(64) NOT NULL COMMENT '尝试登录的用户名',
    `success`     TINYINT UNSIGNED NOT NULL COMMENT '是否成功：1是 0否',
    `fail_reason` VARCHAR(128) NULL     DEFAULT NULL COMMENT '失败原因，仅内部审计使用',
    `client_ip`   VARCHAR(64) NULL     DEFAULT NULL COMMENT '客户端IP',
    `user_agent`  VARCHAR(512) NULL     DEFAULT NULL COMMENT 'User-Agent',
    `trace_id`    VARCHAR(64) NULL     DEFAULT NULL COMMENT '链路追踪ID',
    `created_at`  DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY           `idx_username_time` (`username`, `created_at` DESC),
    KEY           `idx_admin_time` (`admin_id`, `created_at` DESC),
    KEY           `idx_ip_time` (`client_ip`, `created_at` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='后台管理员登录日志表';

CREATE TABLE `t_customer_login_log`
(
    `id`          BIGINT UNSIGNED  NOT NULL COMMENT '日志ID，雪花',
    `customer_id` BIGINT UNSIGNED  NULL     DEFAULT NULL COMMENT '消费者ID，失败时可能为空',
    `phone`       VARCHAR(20) NOT NULL COMMENT '尝试登录的手机号',
    `login_type`  VARCHAR(16) NOT NULL COMMENT '登录方式：SMS/PASSWORD/WECHAT/ALIPAY/APPLE',
    `success`     TINYINT UNSIGNED NOT NULL COMMENT '是否成功',
    `fail_reason` VARCHAR(128) NULL     DEFAULT NULL COMMENT '失败原因',
    `client_ip`   VARCHAR(64) NULL     DEFAULT NULL COMMENT '客户端IP',
    `user_agent`  VARCHAR(512) NULL     DEFAULT NULL COMMENT 'User-Agent',
    `trace_id`    VARCHAR(64) NULL     DEFAULT NULL COMMENT '链路追踪ID',
    `created_at`  DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    KEY           `idx_phone_time` (`phone`, `created_at` DESC),
    KEY           `idx_customer_time` (`customer_id`, `created_at` DESC),
    KEY           `idx_ip_time` (`client_ip`, `created_at` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='C端登录日志表';

CREATE TABLE `t_customer_refresh_token`
(
    `id`          BIGINT UNSIGNED  NOT NULL COMMENT '主键，雪花',
    `customer_id` BIGINT UNSIGNED  NOT NULL COMMENT '消费者ID',
    `token_hash`  VARCHAR(128) NOT NULL COMMENT 'Refresh Token 的 SHA-256 哈希，禁止存明文',
    `client_type` VARCHAR(16)  NOT NULL COMMENT '客户端：APP/WEB/H5/MINI_PROGRAM',
    `device_id`   VARCHAR(64) NULL     DEFAULT NULL COMMENT '设备标识',
    `expires_at`  DATETIME(3)      NOT NULL COMMENT '过期时间',
    `revoked`     TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否撤销',
    `created_at`  DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_token_hash` (`token_hash`),
    KEY           `idx_customer_client` (`customer_id`, `client_type`, `revoked`, `expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='C端刷新令牌表';
-- 应用账号授权：与 mall_product / mall_user 一致，mall_rw 同时访问认证库
GRANT ALL PRIVILEGES ON `mall_auth`.* TO 'mall_rw'@'%';
FLUSH PRIVILEGES;
