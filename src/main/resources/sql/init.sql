-- 次元广场数据库初始化脚本
-- 数据库: square_dimension
-- 字符集: utf8mb4

CREATE DATABASE IF NOT EXISTS `square_dimension`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE `square_dimension`;

-- 用户表
CREATE TABLE IF NOT EXISTS `user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `username` VARCHAR(64) NOT NULL COMMENT '用户名',
    `password` VARCHAR(128) NOT NULL COMMENT '密码',
    `nickname` VARCHAR(64) DEFAULT NULL COMMENT '昵称',
    `avatar` VARCHAR(512) DEFAULT NULL COMMENT '头像URL',
    `email` VARCHAR(128) DEFAULT NULL COMMENT '邮箱',
    `phone` VARCHAR(32) DEFAULT NULL COMMENT '手机号',
    `gender` TINYINT DEFAULT 0 COMMENT '性别: 0-未知 1-男 2-女',
    `status` TINYINT DEFAULT 1 COMMENT '状态: 0-禁用 1-启用',
    `last_login_time` DATETIME DEFAULT NULL COMMENT '最后登录时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除 1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- 用户IP偏好标签表
CREATE TABLE IF NOT EXISTS `user_ip_tag` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `tag_name` VARCHAR(64) NOT NULL COMMENT '标签名',
    `tag_type` VARCHAR(16) NOT NULL DEFAULT 'IP' COMMENT '标签类型: IP/FLOOR/CATEGORY/CUSTOM',
    `tag_weight` INT DEFAULT 0 COMMENT '标签权重',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_user_type` (`user_id`, `tag_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户IP偏好标签表';

-- 用户足迹表
CREATE TABLE IF NOT EXISTS `user_footprint` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `target_type` VARCHAR(32) NOT NULL COMMENT '目标类型: IP/ACTIVITY/PRODUCT/STORE',
    `target_id` BIGINT NOT NULL COMMENT '目标ID',
    `target_title` VARCHAR(256) DEFAULT NULL COMMENT '目标标题',
    `target_cover` VARCHAR(512) DEFAULT NULL COMMENT '目标封面',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户足迹表';

-- 用户收藏表
CREATE TABLE IF NOT EXISTS `user_favorite` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `target_type` VARCHAR(32) NOT NULL COMMENT '目标类型: IP/ACTIVITY/PRODUCT/STORE',
    `target_id` BIGINT NOT NULL COMMENT '目标ID',
    `target_title` VARCHAR(256) DEFAULT NULL COMMENT '目标标题',
    `target_cover` VARCHAR(512) DEFAULT NULL COMMENT '目标封面',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_target` (`user_id`, `target_type`, `target_id`),
    KEY `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户收藏表';

-- IP（作品/知识产权）表
CREATE TABLE IF NOT EXISTS `ip` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `name` VARCHAR(128) NOT NULL COMMENT 'IP名称',
    `name_en` VARCHAR(256) DEFAULT NULL COMMENT 'IP英文名',
    `description` TEXT COMMENT 'IP描述',
    `cover` VARCHAR(512) DEFAULT NULL COMMENT '封面URL',
    `category_id` BIGINT DEFAULT NULL COMMENT '分类ID',
    `category_name` VARCHAR(64) DEFAULT NULL COMMENT '分类名称',
    `producer` VARCHAR(128) DEFAULT NULL COMMENT '制作方',
    `release_time` DATETIME DEFAULT NULL COMMENT '发行时间',
    `heat_score` INT DEFAULT 0 COMMENT '热度分',
    `status` TINYINT DEFAULT 1 COMMENT '状态: 0-禁用 1-启用',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_category` (`category_id`),
    KEY `idx_heat_score` (`heat_score`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='IP（作品/知识产权）表';

-- 活动表
CREATE TABLE IF NOT EXISTS `activity` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `title` VARCHAR(256) NOT NULL COMMENT '活动标题',
    `subtitle` VARCHAR(512) DEFAULT NULL COMMENT '活动副标题',
    `cover` VARCHAR(512) DEFAULT NULL COMMENT '封面URL',
    `activity_type` VARCHAR(64) DEFAULT NULL COMMENT '活动类型',
    `start_time` DATETIME DEFAULT NULL COMMENT '开始时间',
    `end_time` DATETIME DEFAULT NULL COMMENT '结束时间',
    `location` VARCHAR(256) DEFAULT NULL COMMENT '活动地点',
    `content` TEXT COMMENT '活动内容',
    `organizer` VARCHAR(128) DEFAULT NULL COMMENT '主办方',
    `heat_score` INT DEFAULT 0 COMMENT '热度分',
    `status` TINYINT DEFAULT 1 COMMENT '状态: 0-禁用 1-启用',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_start_time` (`start_time`),
    KEY `idx_heat_score` (`heat_score`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='活动表';

-- 商品表
CREATE TABLE IF NOT EXISTS `product` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `name` VARCHAR(256) NOT NULL COMMENT '商品名称',
    `description` TEXT COMMENT '商品描述',
    `cover` VARCHAR(512) DEFAULT NULL COMMENT '封面URL',
    `images` VARCHAR(2048) DEFAULT NULL COMMENT '图片列表(JSON)',
    `ip_id` BIGINT DEFAULT NULL COMMENT '所属IP ID',
    `category_id` BIGINT DEFAULT NULL COMMENT '分类ID',
    `store_id` BIGINT NOT NULL COMMENT '店铺ID',
    `price` DECIMAL(12, 2) NOT NULL DEFAULT '0.00' COMMENT '售价',
    `original_price` DECIMAL(12, 2) DEFAULT NULL COMMENT '原价',
    `stock` INT NOT NULL DEFAULT 0 COMMENT '库存',
    `sale_count` INT DEFAULT 0 COMMENT '销量',
    `heat_score` INT DEFAULT 0 COMMENT '热度分',
    `status` TINYINT DEFAULT 1 COMMENT '状态: 0-下架 1-上架',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_ip_id` (`ip_id`),
    KEY `idx_store_id` (`store_id`),
    KEY `idx_category_id` (`category_id`),
    KEY `idx_heat_score` (`heat_score`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品表';

-- 店铺表
CREATE TABLE IF NOT EXISTS `store` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id` BIGINT NOT NULL COMMENT '店主用户ID',
    `name` VARCHAR(128) NOT NULL COMMENT '店铺名称',
    `logo` VARCHAR(512) DEFAULT NULL COMMENT '店铺Logo',
    `description` TEXT COMMENT '店铺描述',
    `address` VARCHAR(512) DEFAULT NULL COMMENT '店铺地址',
    `phone` VARCHAR(32) DEFAULT NULL COMMENT '联系电话',
    `heat_score` INT DEFAULT 0 COMMENT '热度分',
    `status` TINYINT DEFAULT 1 COMMENT '状态: 0-关闭 1-营业',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_heat_score` (`heat_score`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='店铺表';

-- 订单表（预留）
CREATE TABLE IF NOT EXISTS `order` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `order_no` VARCHAR(64) NOT NULL COMMENT '订单编号',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `store_id` BIGINT NOT NULL COMMENT '店铺ID',
    `product_id` BIGINT NOT NULL COMMENT '商品ID',
    `quantity` INT NOT NULL DEFAULT 1 COMMENT '购买数量',
    `total_amount` DECIMAL(12, 2) NOT NULL DEFAULT '0.00' COMMENT '订单总金额',
    `pay_amount` DECIMAL(12, 2) NOT NULL DEFAULT '0.00' COMMENT '实付金额',
    `order_status` TINYINT DEFAULT 0 COMMENT '订单状态: 0-待支付 1-已支付 2-已发货 3-已完成 4-已取消',
    `pay_status` TINYINT DEFAULT 0 COMMENT '支付状态: 0-未支付 1-已支付 2-已退款',
    `pay_time` DATETIME DEFAULT NULL COMMENT '支付时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_store_id` (`store_id`),
    KEY `idx_product_id` (`product_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表（预留）';

-- 用户活动报名表
CREATE TABLE IF NOT EXISTS `user_activity_signup` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `activity_id` BIGINT NOT NULL COMMENT '活动ID',
    `signup_dates` VARCHAR(512) DEFAULT NULL COMMENT '预约日期JSON数组，如 ["2026-07-01","2026-07-02"]',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_activity` (`user_id`, `activity_id`),
    KEY `idx_activity_id` (`activity_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户活动报名表';

-- 评论表（预留）
CREATE TABLE IF NOT EXISTS `comment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `target_type` VARCHAR(32) NOT NULL COMMENT '目标类型: PRODUCT/ACTIVITY/STORE/IP',
    `target_id` BIGINT NOT NULL COMMENT '目标ID',
    `parent_id` BIGINT DEFAULT 0 COMMENT '父评论ID, 0为顶级评论',
    `content` TEXT NOT NULL COMMENT '评论内容',
    `score` TINYINT DEFAULT 5 COMMENT '评分: 1-5',
    `like_count` INT DEFAULT 0 COMMENT '点赞数',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_target` (`target_type`, `target_id`),
    KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论表（预留）';
