-- ============================================================
-- 维度广场 - 演示数据填充
-- 顺序：清空 → 活动 → 店铺 → 商品 → 活动-商家关联
-- ============================================================

-- 1. 清空（保留用户和IP）
DELETE FROM activity_store;
DELETE FROM activity;
DELETE FROM product;
DELETE FROM store;

-- 2. 插入 8 个活动
INSERT INTO activity
    (title, subtitle, cover, activity_type, total_limit, signup_count,
     start_time, end_time, location, content, description, images, tags, organizer, heat_score, status)
VALUES
    -- A1 间谍过家家（双场次，单条记录，时间段合并展示，描述里说明）
    ('间谍过家家夏日主题联动快闪', '与黄昏一家共度清凉夏日',
     '/static/activity/a1_spy_family.svg', '快闪', 200, 87,
     '2026-07-04 10:00:00', '2026-07-12 22:00:00', '次元广场 LG层 中庭广场',
     '阿尼亚、约尔、黄昏全员到齐，限定周边+主题咖啡+打卡点',
     '阿妮娅、约尔、黄昏全员到齐，限定周边+主题咖啡+打卡点。活动分两个场次：7月4日-7月5日为第一场，7月11日-7月12日为第二场。现场设有阿妮娅表情包拍照墙、约尔 coser 见面会、限定徽章与立牌首发，凡购票入场即可获赠官方透卡一张。',
     JSON_ARRAY('/static/activity/a1_spy_family_g1.svg','/static/activity/a1_spy_family_g2.svg','/static/activity/a1_spy_family_g3.svg'),
     JSON_ARRAY('官方授权','限定首发','coser见面会','主题咖啡'),
     '次元广场 × SPY×FAMILY 中国官方', 95, 1),

    -- A2 原神 枫丹巡礼
    ('原神「枫丹巡礼」主题快闪店', '走进水之国度，邂逅枫丹伙伴',
     '/static/activity/a2_genshin_fontaine.svg', '快闪', 300, 256,
     '2026-07-08 10:00:00', '2026-07-20 22:00:00', '次元广场 F1层 中庭',
     '枫丹水之神主题快闪，限定周边+水之国度打卡',
     '以原神 4.0 枫丹版本为主题打造的水之国沉浸式快闪店。现场还原枫丹廷歌剧院、水下宝箱、海祇岛等经典场景，展出芙宁娜、那维莱特、林尼等限定周边。每日限定时段设有水神祈愿仪式互动、剧情 coser 巡游，完成打卡可兑换官方周边小礼品。',
     JSON_ARRAY('/static/activity/a2_genshin_g1.svg','/static/activity/a2_genshin_g2.svg','/static/activity/a2_genshin_g3.svg'),
     JSON_ARRAY('原神官方','沉浸式','打卡集章','限定周边'),
     '次元广场 × miHoYo', 99, 1),

    -- A3 夏日综合动漫周边交换市集
    ('夏日综合动漫周边交换市集', '来交换你手中闲置的谷子吧',
     '/static/activity/a3_summer_market.svg', '市集', 500, 412,
     '2026-07-04 10:00:00', '2026-07-06 22:00:00', '次元广场 LG层 中庭广场',
     '30+ 摊主参与，徽章/立牌/拍立得交换',
     '夏日最大的动漫周边跳蚤市集，30+ 资深摊主齐聚。涵盖徽章、立牌、亚克力、海报、拍立得、小卡、手办等多品类。支持线上预约摊位、现场自由交换。每日设有「幸运交换轮盘」互动，交换成功可获赠官方小礼物。',
     JSON_ARRAY('/static/activity/a3_summer_g1.svg','/static/activity/a3_summer_g2.svg'),
     JSON_ARRAY('摊主招募','自由交换','官方打卡','限定小礼品'),
     '次元广场市集组委会', 88, 1),

    -- A4 暑期次元摊主嘉年华
    ('暑期次元摊主嘉年华', '摆摊、演出、社交一站式体验',
     '/static/activity/a4_seller_carnival.svg', '市集', 400, 298,
     '2026-07-18 10:00:00', '2026-07-20 22:00:00', '次元广场 LG层 中庭广场',
     '3天 60+ 摊主，舞台演出+摊位销售',
     '为期三天的暑期摊主嘉年华，60+ 优质摊主参与售卖，品类覆盖周边、谷子、手作、cos 服装等。每日下午 14:00-16:00 设有舞台表演时段，包括宅舞、翻唱、cosplay 大赛。',
     JSON_ARRAY('/static/activity/a4_seller_g1.svg','/static/activity/a4_seller_g2.svg','/static/activity/a4_seller_g3.svg'),
     JSON_ARRAY('宅舞大赛','cosplay比赛','60+摊主','舞台演出'),
     '次元广场 × 暑期漫展组', 92, 1),

    -- A5 商场动漫舞蹈现场演出活动（周六限定）
    ('商场动漫舞蹈现场演出活动', '周六下午，一起来看宅舞吧',
     '/static/activity/a5_dance.svg', '宅舞', 150, 89,
     '2026-08-01 14:00:00', '2026-08-31 18:00:00', '次元广场 LG层 中庭广场',
     '8月每周六 14:00-18:00，多舞种接力',
     '整个 8 月，每周六下午 14:00-18:00 在 LG 层中庭广场举办现场动漫舞蹈演出。涵盖宅舞、jpop、waacking、hiphop、cosplay 走秀等节目，由本地知名舞见和社团联合呈现。场场设有观众抽奖，限量周边礼品。',
     JSON_ARRAY('/static/activity/a5_dance_g1.svg','/static/activity/a5_dance_g2.svg'),
     JSON_ARRAY('宅舞','舞见','周六限定','观众抽奖'),
     '次元广场 × 街舞协会', 86, 1),

    -- A6 暑期动漫角色装扮打卡活动
    ('暑期动漫角色装扮打卡活动', 'cos 装扮+全馆打卡，赢取万元大奖',
     '/static/activity/a6_cos_checkin.svg', '自由行', 1000, 567,
     '2026-08-10 10:00:00', '2026-08-25 22:00:00', '次元广场 全馆',
     '全馆8个打卡点，集齐印章兑换终极大奖',
     '活动期间 cos 装扮的顾客可在全馆 8 个指定打卡点完成拍照打卡，集齐 8 枚印章即可兑换限定官方周边礼包。每周日下午 14:00 在 F2 层举办 cosplay 大赛，设有最佳人气奖、最佳还原奖等多个奖项，奖金最高 10000 元。',
     JSON_ARRAY('/static/activity/a6_cos_g1.svg','/static/activity/a6_cos_g2.svg'),
     JSON_ARRAY('cos大赛','万元奖金','全馆打卡','最佳人气奖'),
     '次元广场 × Cosplay 同盟', 90, 1),

    -- A7 动漫周边手工创作工坊
    ('动漫周边手工创作工坊', '亲手做一份独一无二的谷子',
     '/static/activity/a7_diy_workshop.svg', '手作', 80, 45,
     '2026-07-05 14:00:00', '2026-07-30 18:00:00', '次元广场 UG层 手作教室',
     '8场主题手作课，专业老师现场教学',
     '为期近一个月的动漫周边手作工坊，每周末设有不同主题课程，包括：亚克力立牌制作、流麻明信片、手绘徽章、扭扭棒挂件、UV 胶饰品、石英砂肌理画等。每场限 10 人，需提前预约，材料费另算。',
     JSON_ARRAY('/static/activity/a7_diy_g1.svg','/static/activity/a7_diy_g2.svg'),
     JSON_ARRAY('手作教学','专业老师','预约制','8场主题'),
     '次元广场 × 手作工坊联盟', 84, 1),

    -- A8 经典怀旧动漫主题摄影展厅
    ('经典怀旧动漫主题摄影展厅', '致敬那些年我们追过的动漫',
     '/static/activity/a8_retro_exhibition.svg', '展览', 500, 378,
     '2026-07-15 10:00:00', '2026-08-28 22:00:00', '次元广场 UG层 摄影展厅',
     '30+ 经典动漫场景复刻，怀旧主题摄影',
     '以 80-00 年代经典动漫为主题的沉浸式摄影展厅，1:1 复刻《灌篮高手》镰仓高校前站、《名侦探柯南》毛利侦探事务所、《EVA》第三新东京市等 30+ 经典动漫场景。专业摄影团队驻场，可付费约拍，也可自带设备自由拍摄。',
     JSON_ARRAY('/static/activity/a8_retro_g1.svg','/static/activity/a8_retro_g2.svg','/static/activity/a8_retro_g3.svg'),
     JSON_ARRAY('怀旧','30+场景','专业摄影','沉浸式'),
     '次元广场 × 怀旧动漫展组委会', 89, 1);
