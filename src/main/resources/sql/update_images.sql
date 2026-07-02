-- ============================================================
-- 更新数据库中已有的图片路径为 .svg
-- 不破坏外键关联（只改路径，不动数据主键）
-- ============================================================

-- 1. 活动: cover + images 中的 .png -> .svg
UPDATE activity
SET cover   = REPLACE(cover, '.png', '.svg'),
    images  = REPLACE(images, '.png', '.svg');

-- 2. 店铺 logo: 统一指向 logo_default.svg
UPDATE store SET logo = '/static/store/logo_default.svg';

-- 3. 店铺 banner: 重新映射到 banner_NN.svg 命名
--    特殊场地
UPDATE store SET banner = '/static/store/banner_lg_00.svg'  WHERE id = 1;
UPDATE store SET banner = '/static/store/banner_ug_00.svg'  WHERE id = 9;
UPDATE store SET banner = '/static/store/banner_f1_00.svg' WHERE id = 17;

--    LG 层 (id 2-8)  / UG 层 (id 10-16)  / F1 层 (id 18-24)  / F2 层 (id 25-31)
UPDATE store
SET banner = CONCAT('/static/store/banner_', LPAD(id, 2, '0'), '.svg')
WHERE id BETWEEN 2  AND 8
   OR id BETWEEN 10 AND 16
   OR id BETWEEN 18 AND 24
   OR id BETWEEN 25 AND 31;

-- 4. 商品: cover + images 中的 .png -> .svg
UPDATE product
SET cover  = REPLACE(cover,  '.png', '.svg'),
    images = REPLACE(images, '.png', '.svg');

-- 校验
SELECT 'activity' AS tbl, COUNT(*) AS svg_cnt FROM activity  WHERE cover LIKE '%.svg'
UNION ALL
SELECT 'store',   COUNT(*) FROM store  WHERE banner LIKE '%.svg'
UNION ALL
SELECT 'product', COUNT(*) FROM product WHERE cover LIKE '%.svg';
