-- ============================================================
-- 维度广场 - 店铺演示数据（28 家：LG7 + UG7 + F1 7 + F2 7）
-- 字段：user_id 统一用 1（admin1）
-- 特殊位置：
--   LG-00 中心广场（活动专用，不卖货）
--   UG-00 摄影展厅
--   F1-00 卡牌对战区
-- 备注：仅预留图片路径，不生成实体文件
-- ============================================================

INSERT INTO store
    (user_id, name, logo, banner, business_hours, rating, position, category, ip_tags, is_recommended,
     description, address, floor, phone, heat_score, status)
VALUES
    -- ============== LG 层（LG1-LG6 商品店，LG-00 广场） ==============
    (1, '次元广场中心广场', '/static/store/logo_default.svg', '/static/store/banner_lg_00.svg',
     '全天开放', 5.0, 'LG-00', '广场', JSON_ARRAY(), 0,
     'LG 层中心活动广场，定期举办漫展、宅舞、cosplay 等线下活动',
     '次元广场 LG层 中央', 'LG', '400-100-0001', 100, 1),

    (1, '谷子屋扭蛋堂', '/static/store/logo_default.svg', '/static/store/banner_02.svg',
     '10:00-22:00', 4.6, 'LG-01', '谷子', JSON_ARRAY('间谍过家家','咒术回战','排球少年','蓝色监狱'), 1,
     '专注正版徽章与亚克力立牌的谷子专营店，扭蛋墙超丰富',
     '次元广场 LG层 01号铺', 'LG', '400-100-0002', 88, 1),

    (1, '三丽鸥彩虹物语', '/static/store/logo_default.svg', '/static/store/banner_03.svg',
     '10:00-22:00', 4.8, 'LG-02', '周边', JSON_ARRAY('三丽鸥'), 1,
     'Hello Kitty、美乐蒂、酷洛米正版周边集合店',
     '次元广场 LG层 02号铺', 'LG', '400-100-0003', 92, 1),

    (1, '动漫星城杂货铺', '/static/store/logo_default.svg', '/static/store/banner_04.svg',
     '10:00-22:00', 4.5, 'LG-03', '周边', JSON_ARRAY('海贼王','火影忍者','龙珠','银魂'), 0,
     '老牌动漫杂货铺，童年回忆杀主题',
     '次元广场 LG层 03号铺', 'LG', '400-100-0004', 80, 1),

    (1, '宝可梦精灵中心', '/static/store/logo_default.svg', '/static/store/banner_05.svg',
     '10:00-22:00', 4.9, 'LG-04', '周边', JSON_ARRAY('宝可梦'), 1,
     '宝可梦官方授权周边店，限定手办与游戏卡',
     '次元广场 LG层 04号铺', 'LG', '400-100-0005', 95, 1),

    (1, '名侦探柯南事务所', '/static/store/logo_default.svg', '/static/store/banner_06.svg',
     '10:00-22:00', 4.7, 'LG-05', '周边', JSON_ARRAY('名侦探柯南'), 0,
     '工藤新一官方周边、毛利侦探事务所主题咖啡',
     '次元广场 LG层 05号铺', 'LG', '400-100-0006', 85, 1),

    (1, '蜜雪次元茶屋', '/static/store/logo_default.svg', '/static/store/banner_07.svg',
     '09:00-22:30', 4.3, 'LG-06', '饮品', JSON_ARRAY(), 0,
     '高性价比茶饮，逛街解渴好搭档',
     '次元广场 LG层 06号铺', 'LG', '400-100-0007', 70, 1),

    (1, '喜茶谷子联名店', '/static/store/logo_default.svg', '/static/store/banner_08.svg',
     '10:00-22:00', 4.6, 'LG-07', '饮品', JSON_ARRAY('间谍过家家','原神'), 1,
     '喜茶与原神/间谍过家家联名饮品店',
     '次元广场 LG层 07号铺', 'LG', '400-100-0008', 82, 1),

    -- ============== UG 层（UG1-UG5 周边饮品，UG-00 摄影展厅，UG6-7 周边） ==============
    (1, '次元摄影展厅', '/static/store/logo_default.svg', '/static/store/banner_ug_00.svg',
     '10:00-22:00', 4.9, 'UG-00', '摄影', JSON_ARRAY('名侦探柯南','灌篮高手','EVA'), 1,
     '经典动漫主题摄影展厅，1:1 复刻 30+ 经典场景',
     '次元广场 UG层 中央', 'UG', '400-100-0010', 96, 1),

    (1, '罗小黑独立手作', '/static/store/logo_default.svg', '/static/store/banner_10.svg',
     '10:00-22:00', 4.7, 'UG-01', '手作', JSON_ARRAY('罗小黑战记'), 0,
     '罗小黑战记官方授权手作工坊，原创手工艺品类丰富',
     '次元广场 UG层 01号铺', 'UG', '400-100-0011', 78, 1),

    (1, '小马宝莉友谊小店', '/static/store/logo_default.svg', '/static/store/banner_11.svg',
     '10:00-22:00', 4.5, 'UG-02', '周边', JSON_ARRAY('小马宝莉'), 0,
     '小马宝莉正版主题周边店',
     '次元广场 UG层 02号铺', 'UG', '400-100-0012', 75, 1),

    (1, '奥特曼之光', '/static/store/logo_default.svg', '/static/store/banner_12.svg',
     '10:00-22:00', 4.8, 'UG-03', '周边', JSON_ARRAY('奥特曼'), 1,
     '奥特曼系列周边专营店，变身器可动人偶齐全',
     '次元广场 UG层 03号铺', 'UG', '400-100-0013', 90, 1),

    (1, 'JOJO奇妙冒险', '/static/store/logo_default.svg', '/static/store/banner_13.svg',
     '10:00-22:00', 4.6, 'UG-04', '周边', JSON_ARRAY('JOJO的奇妙冒险'), 0,
     'JOJO官方授权周边，替身使者立牌专区',
     '次元广场 UG层 04号铺', 'UG', '400-100-0014', 76, 1),

    (1, '奈雪的二次元联名', '/static/store/logo_default.svg', '/static/store/banner_14.svg',
     '10:00-22:00', 4.5, 'UG-05', '饮品', JSON_ARRAY('时光代理人','一人之下'), 0,
     '奈雪与国产动漫联名饮品店',
     '次元广场 UG层 05号铺', 'UG', '400-100-0015', 72, 1),

    (1, '灵能百分百热血铺', '/static/store/logo_default.svg', '/static/store/banner_15.svg',
     '10:00-22:00', 4.4, 'UG-06', '周边', JSON_ARRAY('灵能百分百','一拳超人'), 0,
     '热血少年向周边专营店',
     '次元广场 UG层 06号铺', 'UG', '400-100-0016', 70, 1),

    (1, '魔卡少女樱魔法小屋', '/static/store/logo_default.svg', '/static/store/banner_16.svg',
     '10:00-22:00', 4.9, 'UG-07', '周边', JSON_ARRAY('魔卡少女樱'), 1,
     '魔卡少女樱官方主题店，可洛魔法杖实体展售',
     '次元广场 UG层 07号铺', 'UG', '400-100-0017', 89, 1),

    -- ============== F1 层（F1-00 卡牌对战区，F1-1~5 周边，F1-6 饮品） ==============
    (1, '次元卡牌对战区', '/static/store/logo_default.svg', '/static/store/banner_f1_00.svg',
     '10:00-22:00', 4.8, 'F1-00', '卡牌', JSON_ARRAY('游戏王','宝可梦','影之诗'), 1,
     '免费开放卡牌对战区，提供桌椅与卡垫，设有每周锦标赛',
     '次元广场 F1层 中央', 'F1', '400-100-0020', 91, 1),

    (1, '原神官方旗舰', '/static/store/logo_default.svg', '/static/store/banner_18.svg',
     '10:00-22:00', 4.9, 'F1-01', '周边', JSON_ARRAY('原神','崩坏3'), 1,
     '原神 miHoYo 官方旗舰周边店',
     '次元广场 F1层 01号铺', 'F1', '400-100-0021', 98, 1),

    (1, '明日方舟罗德岛', '/static/store/logo_default.svg', '/static/store/banner_19.svg',
     '10:00-22:00', 4.7, 'F1-02', '周边', JSON_ARRAY('明日方舟'), 0,
     '明日方舟官方授权周边店',
     '次元广场 F1层 02号铺', 'F1', '400-100-0022', 84, 1),

    (1, '咒术回战涩谷店', '/static/store/logo_default.svg', '/static/store/banner_20.svg',
     '10:00-22:00', 4.6, 'F1-03', '周边', JSON_ARRAY('咒术回战','电锯人'), 0,
     '咒术回战、电锯人主题周边店',
     '次元广场 F1层 03号铺', 'F1', '400-100-0023', 78, 1),

    (1, '魔道祖师云梦阁', '/static/store/logo_default.svg', '/static/store/banner_21.svg',
     '10:00-22:00', 4.7, 'F1-04', '周边', JSON_ARRAY('魔道祖师','天官赐福'), 0,
     '墨香铜臭宇宙周边集合店',
     '次元广场 F1层 04号铺', 'F1', '400-100-0024', 82, 1),

    (1, '鬼灭之刃无限城', '/static/store/logo_default.svg', '/static/store/banner_22.svg',
     '10:00-22:00', 4.6, 'F1-05', '周边', JSON_ARRAY('鬼灭之刃'), 0,
     '鬼灭之刃官方授权周边店',
     '次元广场 F1层 05号铺', 'F1', '400-100-0025', 80, 1),

    (1, '星巴克次元联名', '/static/store/logo_default.svg', '/static/store/banner_23.svg',
     '08:00-22:00', 4.5, 'F1-06', '饮品', JSON_ARRAY('间谍过家家','三丽鸥'), 0,
     '星巴克与二次元 IP 联名主题店',
     '次元广场 F1层 06号铺', 'F1', '400-100-0026', 75, 1),

    (1, '进击的巨人墙外卖部', '/static/store/logo_default.svg', '/static/store/banner_24.svg',
     '10:00-22:00', 4.5, 'F1-07', '周边', JSON_ARRAY('进击的巨人'), 0,
     '进击的巨人官方周边，兵团徽章专区',
     '次元广场 F1层 07号铺', 'F1', '400-100-0027', 74, 1),

    -- ============== F2 层（7 家餐饮：4 正餐 + 2 饮品 + 1 简餐） ==============
    (1, '海底捞次元主题店', '/static/store/logo_default.svg', '/static/store/banner_25.svg',
     '11:00-02:00', 4.7, 'F2-01', '餐饮', JSON_ARRAY('间谍过家家','原神'), 1,
     '海底捞与二次元 IP 联名主题火锅店，等位区提供手办观赏',
     '次元广场 F2层 01号铺', 'F2', '400-100-0030', 90, 1),

    (1, '麦当劳次元快餐厅', '/static/store/logo_default.svg', '/static/store/banner_26.svg',
     '07:00-23:00', 4.5, 'F2-02', '餐饮', JSON_ARRAY('三丽鸥','宝可梦'), 0,
     '麦当劳与三丽鸥/宝可梦联名主题快餐厅',
     '次元广场 F2层 02号铺', 'F2', '400-100-0031', 85, 1),

    (1, '必胜客宅舞餐厅', '/static/store/logo_default.svg', '/static/store/banner_27.svg',
     '11:00-22:00', 4.4, 'F2-03', '餐饮', JSON_ARRAY('海贼王','蓝色监狱'), 0,
     '必胜客与 JUMP 系动漫联名披萨店',
     '次元广场 F2层 03号铺', 'F2', '400-100-0032', 78, 1),

    (1, '肯德基原神店', '/static/store/logo_default.svg', '/static/store/banner_28.svg',
     '07:00-23:00', 4.5, 'F2-04', '餐饮', JSON_ARRAY('原神'), 0,
     '肯德基与原神联名主题快餐店',
     '次元广场 F2层 04号铺', 'F2', '400-100-0033', 82, 1),

    (1, '瑞幸咖啡次元联名', '/static/store/logo_default.svg', '/static/store/banner_29.svg',
     '08:00-22:00', 4.4, 'F2-05', '饮品', JSON_ARRAY('间谍过家家','咒术回战'), 0,
     '瑞幸与二次元 IP 联名咖啡',
     '次元广场 F2层 05号铺', 'F2', '400-100-0034', 70, 1),

    (1, '蜜雪冰城', '/static/store/logo_default.svg', '/static/store/banner_30.svg',
     '09:00-23:00', 4.3, 'F2-06', '饮品', JSON_ARRAY(), 0,
     '高性价比茶饮连锁',
     '次元广场 F2层 06号铺', 'F2', '400-100-0035', 68, 1),

    (1, '寿司郎次元店', '/static/store/logo_default.svg', '/static/store/banner_31.svg',
     '11:00-22:00', 4.6, 'F2-07', '餐饮', JSON_ARRAY('海贼王'), 0,
     '寿司郎与海贼王联名回转寿司店',
     '次元广场 F2层 07号铺', 'F2', '400-100-0036', 80, 1);
