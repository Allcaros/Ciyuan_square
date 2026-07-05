-- ============================================================
-- 更新数据库中已有的图片路径为 .svg
-- 不破坏外键关联（只改路径，不动数据主键）
--
-- 店铺 banner 说明：
--   banner_NN.svg  ←  普通店铺（NN = 补零后的 store id，2~31）
--   banner_lg_00.svg  ←  LG 中心广场（id=1，活动专用场地）
--   banner_ug_00.svg  ←  UG 摄影展厅（id=9）
--   banner_f1_00.svg  ←  F1 卡牌对战区（id=17）
-- ============================================================

-- 1. 活动：cover + images 里的 .png -> .svg
UPDATE activity
SET cover  = REPLACE(cover,  '.png', '.svg'),
    images = REPLACE(images, '.png', '.svg')
WHERE cover  LIKE '%.png'
   OR images LIKE '%.png';

-- 2. 店铺 logo：统一指向 logo_default.svg
UPDATE store SET logo = '/static/store/logo_default.svg'
WHERE logo <> '/static/store/logo_default.svg';

-- 3. 店铺 banner：每个 id 显式写一行
UPDATE store SET banner = '/static/store/banner_lg_00.svg'  WHERE id = 1;
UPDATE store SET banner = '/static/store/banner_02.svg'     WHERE id = 2;
UPDATE store SET banner = '/static/store/banner_03.svg'     WHERE id = 3;
UPDATE store SET banner = '/static/store/banner_04.svg'     WHERE id = 4;
UPDATE store SET banner = '/static/store/banner_05.svg'     WHERE id = 5;
UPDATE store SET banner = '/static/store/banner_06.svg'     WHERE id = 6;
UPDATE store SET banner = '/static/store/banner_07.svg'     WHERE id = 7;
UPDATE store SET banner = '/static/store/banner_08.svg'     WHERE id = 8;
UPDATE store SET banner = '/static/store/banner_ug_00.svg'  WHERE id = 9;
UPDATE store SET banner = '/static/store/banner_10.svg'     WHERE id = 10;
UPDATE store SET banner = '/static/store/banner_11.svg'     WHERE id = 11;
UPDATE store SET banner = '/static/store/banner_12.svg'     WHERE id = 12;
UPDATE store SET banner = '/static/store/banner_13.svg'     WHERE id = 13;
UPDATE store SET banner = '/static/store/banner_14.svg'     WHERE id = 14;
UPDATE store SET banner = '/static/store/banner_15.svg'     WHERE id = 15;
UPDATE store SET banner = '/static/store/banner_16.svg'     WHERE id = 16;
UPDATE store SET banner = '/static/store/banner_f1_00.svg' WHERE id = 17;
UPDATE store SET banner = '/static/store/banner_18.svg'     WHERE id = 18;
UPDATE store SET banner = '/static/store/banner_19.svg'     WHERE id = 19;
UPDATE store SET banner = '/static/store/banner_20.svg'     WHERE id = 20;
UPDATE store SET banner = '/static/store/banner_21.svg'     WHERE id = 21;
UPDATE store SET banner = '/static/store/banner_22.svg'     WHERE id = 22;
UPDATE store SET banner = '/static/store/banner_23.svg'     WHERE id = 23;
UPDATE store SET banner = '/static/store/banner_24.svg'     WHERE id = 24;
UPDATE store SET banner = '/static/store/banner_25.svg'     WHERE id = 25;
UPDATE store SET banner = '/static/store/banner_26.svg'     WHERE id = 26;
UPDATE store SET banner = '/static/store/banner_27.svg'     WHERE id = 27;
UPDATE store SET banner = '/static/store/banner_28.svg'     WHERE id = 28;
UPDATE store SET banner = '/static/store/banner_29.svg'     WHERE id = 29;
UPDATE store SET banner = '/static/store/banner_30.svg'     WHERE id = 30;
UPDATE store SET banner = '/static/store/banner_31.svg'     WHERE id = 31;

-- 4. 商品：cover + images 里的 .png -> .svg
UPDATE product
SET cover  = REPLACE(cover,  '.png', '.svg'),
    images = REPLACE(images, '.png', '.svg');

-- ============================================================
-- 校验
-- ============================================================
SELECT 'activity' AS tbl, COUNT(*) AS svg_cnt FROM activity  WHERE cover LIKE '%.svg'
UNION ALL
SELECT 'store',   COUNT(*) FROM store  WHERE banner LIKE '%.svg'
UNION ALL
SELECT 'product', COUNT(*) FROM product WHERE cover LIKE '%.svg';
