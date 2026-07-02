-- ============================================================
-- 维度广场 - 演示数据一站式导入
-- 适用：MySQL 8.0+ (使用 JSON 字段)
-- 执行顺序：清空 → 活动 → 店铺 → 商品 → 关联
-- ============================================================

SOURCE d:/vibe-1.2-basic-data/backend/src/main/resources/sql/seed_data_part1_activity.sql
SOURCE d:/vibe-1.2-basic-data/backend/src/main/resources/sql/seed_data_part2_store.sql
SOURCE d:/vibe-1.2-basic-data/backend/src/main/resources/sql/seed_data_part3_product.sql
SOURCE d:/vibe-1.2-basic-data/backend/src/main/resources/sql/seed_data_part4_activity_store.sql

SELECT '=== 入库统计 ===' AS '';
SELECT '活动数量' AS 项, COUNT(*) AS 值 FROM activity
UNION ALL SELECT '店铺数量', COUNT(*) FROM store
UNION ALL SELECT '商品数量', COUNT(*) FROM product
UNION ALL SELECT '活动-商家关联数', COUNT(*) FROM activity_store;
