SET NAMES utf8mb4;

USE `mall_user`;
-- 超级管理员，初始密码 admin123（BCrypt strength 12），首次登录后必须修改
INSERT INTO `t_admin_user` (`id`, `username`, `password`, `real_name`, `status`)
VALUES (1, 'admin', '$2a$12$hzMp4Q9Nnto.Db1NVH4m/uD/7e.bpD96h02sr1kwrbKJm0ZC5os7K', '超级管理员', 1);

INSERT INTO `t_admin_role` (`id`, `role_code`, `role_name`)
VALUES (1, 'SUPER_ADMIN', '超级管理员'),
       (2, 'PRODUCT_OPERATOR', '商品运营'),
       (3, 'ORDER_CUSTOMER_SERVICE', '订单客服'),
       (4, 'FINANCE', '财务'),
       (5, 'WAREHOUSE', '仓储管理员');

INSERT INTO `t_admin_permission` (`id`, `permission_code`, `permission_name`, `module`)
VALUES (1, 'product:CREATE', '创建商品', 'product'),
       (2, 'product:UPDATE', '更新商品', 'product'),
       (3, 'product:DELETE', '删除商品', 'product'),
       (4, 'product:VIEW', '查看商品', 'product'),
       (5, 'order:VIEW', '查看订单', 'order'),
       (6, 'order:REFUND', '订单退款', 'order'),
       (7, 'customer:VIEW', '查看消费者', 'customer'),
       (8, 'customer:DISABLE', '禁用消费者', 'customer'),
       (9, 'finance:VIEW', '查看财务', 'finance'),
       (10, 'finance:SETTLE', '财务结算', 'finance'),
       (14, 'product:PUBLISH',   '上架商品', 'product'),
       (15, 'product:OFF_SHELF', '下架商品', 'product'),
       (16, 'inventory:ADJUST',  '调整库存', 'inventory');

-- 超级管理员绑定全部权限
INSERT INTO `t_admin_user_role` (`id`, `admin_id`, `role_id`)
VALUES (1, 1, 1);
INSERT INTO `t_admin_role_permission` (`id`, `role_id`, `permission_id`)
SELECT id, 1, id
FROM `t_admin_permission`;

-- 商品运营角色
INSERT INTO `t_admin_role_permission` (`id`, `role_id`, `permission_id`)
VALUES (100, 2, 1),
       (101, 2, 2),
       (102, 2, 4);

-- 订单客服角色
INSERT INTO `t_admin_role_permission` (`id`, `role_id`, `permission_id`)
VALUES (200, 3, 5),
       (201, 3, 6),
       (202, 3, 7);

-- 商品运营（role_id=2）绑定新权限
INSERT IGNORE INTO `t_admin_role_permission` (`id`, `role_id`, `permission_id`) VALUES
  (62, 2, 14),
  (63, 2, 15);

-- 仓储管理员：库存调整
INSERT IGNORE INTO `t_admin_role_permission` (`id`, `role_id`, `permission_id`)
VALUES (500, 5, 16);