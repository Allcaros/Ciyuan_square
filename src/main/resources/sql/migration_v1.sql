-- ============================================================
-- 维度广场 - 数据迁移脚本 V1
-- 作用：扩充字段以支持前端详情页所有展示
-- 适用：MySQL 8.0+
-- ============================================================

-- 1. activity 表加字段（total_limit/description/images/tags/signup_count）
ALTER TABLE activity
    ADD COLUMN total_limit INT NOT NULL DEFAULT 0 COMMENT '报名总名额' AFTER activity_type,
    ADD COLUMN description TEXT COMMENT '活动详细介绍' AFTER content,
    ADD COLUMN images JSON COMMENT '活动图片组JSON数组' AFTER description,
    ADD COLUMN tags JSON COMMENT '活动亮点标签JSON数组' AFTER images,
    ADD COLUMN signup_count INT NOT NULL DEFAULT 0 COMMENT '已报名人数' AFTER total_limit;

-- 2. store 表加字段（floor/banner/business_hours/rating/position/category）
ALTER TABLE store
    ADD COLUMN floor VARCHAR(16) NOT NULL DEFAULT 'F1' COMMENT '楼层：-1/LG/UG/F1/F2' AFTER address,
    ADD COLUMN banner VARCHAR(512) DEFAULT NULL COMMENT '店铺门面图' AFTER logo,
    ADD COLUMN business_hours VARCHAR(64) DEFAULT NULL COMMENT '营业时间，如 10:00-22:00' AFTER banner,
    ADD COLUMN rating DECIMAL(3,1) NOT NULL DEFAULT 5.0 COMMENT '评分0-5' AFTER business_hours,
    ADD COLUMN position VARCHAR(32) DEFAULT NULL COMMENT '位置编号如 LG-08' AFTER rating,
    ADD COLUMN category VARCHAR(32) NOT NULL DEFAULT '周边' COMMENT '店铺分类：周边/餐饮/饮品/谷子/剧场/手作/摄影/卡牌/广场' AFTER position,
    ADD COLUMN ip_tags JSON DEFAULT NULL COMMENT 'IP标签JSON数组' AFTER category,
    ADD COLUMN is_recommended TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否推荐' AFTER ip_tags,
    ADD KEY idx_floor (floor),
    ADD KEY idx_category (category);

-- 3. product 表 images 已经是 VARCHAR(2048)，无需再加
--    仅补 sales_count 字段（实际字段名是 sale_count，已存在）

-- 4. 活动-商家关联表（多对多）
CREATE TABLE IF NOT EXISTS activity_store (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    store_id BIGINT NOT NULL COMMENT '店铺ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_activity_store (activity_id, store_id),
    KEY idx_store_id (store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='活动-商家关联表';
