-- ============================================================
-- 维度广场 - 商品演示数据（50 条）
-- 字段：images VARCHAR(2048) 存 JSON 字符串，specs 暂用 description
-- 分配原则：每个周边店 2-3 个商品，按 IP 区分
-- IP ID 范围：129-160
-- 店铺 ID 范围：1-28（按 seed_data_part2_store.sql 插入顺序）
--   1=LG广场 2=谷子屋 3=三丽鸥 4=动漫星城 5=宝可梦 6=柯南 7=蜜雪LG 8=喜茶LG
--   9=UG展厅 10=罗小黑 11=小马 12=奥特曼 13=JOJO 14=奈雪 15=灵能 16=魔卡
--   17=F1卡牌区 18=原神旗舰 19=明日方舟 20=咒术 21=魔道 22=鬼灭 23=星巴克 24=巨人
--   25=海底捞 26=麦当劳 27=必胜客 28=肯德基 29=瑞幸 30=蜜雪 31=寿司郎
-- ============================================================

INSERT INTO product
    (name, description, cover, images, ip_id, category_id, store_id, price, original_price,
     stock, sale_count, heat_score, status)
VALUES
    -- 谷子屋扭蛋堂 (id=2) - 徽章/立牌/拍立得
    ('间谍过家家 阿妮娅 圆角金属徽章', '58mm 圆角金属徽章，阿妮娅表情包系列', '/static/product/p01.svg', JSON_ARRAY('/static/product/p01_1.svg'), 144, 1, 2, 18.00, 25.00, 100, 50, 88, 1),
    ('咒术回战 五条悟 亚克力立牌', '15cm 透明亚克力立牌，附底座', '/static/product/p02.svg', JSON_ARRAY('/static/product/p02_1.svg'), 142, 1, 2, 35.00, 45.00, 80, 30, 90, 1),
    ('排球少年 及川彻 拍立得卡片', '3寸拍立得风格卡片，一套5张', '/static/product/p03.svg', JSON_ARRAY('/static/product/p03_1.svg'), 149, 1, 2, 25.00, 32.00, 60, 25, 75, 1),

    -- 三丽鸥彩虹物语 (id=3) - 玩偶/挂件
    ('Hello Kitty 30周年 毛绒玩偶', '30cm 经典蝴蝶结 Hello Kitty 毛绒', '/static/product/p04.svg', JSON_ARRAY('/static/product/p04_1.svg'), 155, 1, 3, 158.00, 198.00, 50, 20, 95, 1),
    ('酷洛米 双子星毛绒挂件', '12cm 双子星造型毛绒挂件，可拆卸', '/static/product/p05.svg', JSON_ARRAY('/static/product/p05_1.svg'), 155, 1, 3, 58.00, 78.00, 80, 35, 82, 1),
    ('美乐蒂 樱花节限定徽章套', '5枚一套，樱花节主题', '/static/product/p06.svg', JSON_ARRAY('/static/product/p06_1.svg'), 155, 1, 3, 48.00, 65.00, 40, 15, 80, 1),

    -- 动漫星城杂货铺 (id=4) - 海贼/火影周边
    ('海贼王 路飞 五档 亚克力立牌', '路飞五档尼卡形态立牌，25cm', '/static/product/p07.svg', JSON_ARRAY('/static/product/p07_1.svg'), 138, 1, 4, 45.00, 60.00, 60, 22, 92, 1),
    ('火影忍者 鸣人 仙人模式海报', 'B2 尺寸高清海报，附赠贴纸', '/static/product/p08.svg', JSON_ARRAY('/static/product/p08_1.svg'), 140, 1, 4, 28.00, 35.00, 100, 45, 86, 1),
    ('龙珠 超级赛亚人 徽章组合', '6枚组合徽章，附收纳盒', '/static/product/p09.svg', JSON_ARRAY('/static/product/p09_1.svg'), 139, 1, 4, 38.00, 48.00, 70, 30, 78, 1),

    -- 宝可梦精灵中心 (id=5) - 手办
    ('宝可梦 皮卡丘 1:1 比例手办', '高约30cm 经典皮卡丘手办', '/static/product/p10.svg', JSON_ARRAY('/static/product/p10_1.svg'), 157, 1, 5, 388.00, 488.00, 30, 12, 99, 1),
    ('宝可梦 伊布家族 毛绒玩偶组', '6只装毛绒，伊布+进化形态', '/static/product/p11.svg', JSON_ARRAY('/static/product/p11_1.svg'), 157, 1, 5, 198.00, 248.00, 40, 18, 94, 1),
    ('宝可梦 集换式卡牌 初始卡组', '官方正版初始卡组，含50张卡', '/static/product/p12.svg', JSON_ARRAY('/static/product/p12_1.svg'), 157, 1, 5, 68.00, 88.00, 80, 40, 88, 1),

    -- 名侦探柯南事务所 (id=6) - 海报/文件袋
    ('柯南 真相永远只有一个 海报', 'A2 尺寸经典海报', '/static/product/p13.svg', JSON_ARRAY('/static/product/p13_1.svg'), 143, 1, 6, 35.00, 45.00, 50, 22, 80, 1),
    ('柯南 A4 文件袋', '防水 A4 文件袋，多款可选', '/static/product/p14.svg', JSON_ARRAY('/static/product/p14_1.svg'), 143, 1, 6, 22.00, 28.00, 100, 45, 70, 1),

    -- 罗小黑独立手作 (id=10) - 手作类
    ('罗小黑战记 无限 立体手作摆件', '纯手作木质立体摆件，限量', '/static/product/p15.svg', JSON_ARRAY('/static/product/p15_1.svg'), 135, 1, 10, 168.00, 218.00, 20, 8, 88, 1),
    ('罗小黑 麻胶材质徽章', '手绘麻胶徽章，每枚独立编号', '/static/product/p16.svg', JSON_ARRAY('/static/product/p16_1.svg'), 135, 1, 10, 32.00, 45.00, 50, 25, 82, 1),

    -- 小马宝莉友谊小店 (id=11) - 玩偶/挂件
    ('小马宝莉 紫悦公主 毛绒玩偶', '25cm 紫悦公主正版毛绒', '/static/product/p17.svg', JSON_ARRAY('/static/product/p17_1.svg'), 159, 1, 11, 128.00, 168.00, 40, 18, 85, 1),
    ('小马宝莉 友谊徽章套', '6枚友谊主题徽章，附图鉴', '/static/product/p18.svg', JSON_ARRAY('/static/product/p18_1.svg'), 159, 1, 11, 42.00, 55.00, 60, 28, 76, 1),

    -- 奥特曼之光 (id=12) - 人偶
    ('奥特曼 迪迦 复合型 可动人偶', '15cm 可动人偶，附光线特效件', '/static/product/p19.svg', JSON_ARRAY('/static/product/p19_1.svg'), 160, 1, 12, 168.00, 218.00, 35, 15, 92, 1),
    ('奥特曼 变身器 道具还原', '神光棒 1:1 道具，发光+音效', '/static/product/p20.svg', JSON_ARRAY('/static/product/p20_1.svg'), 160, 1, 12, 248.00, 298.00, 25, 10, 90, 1),
    ('奥特曼 圆谷 50周年 立牌套', '8个经典奥特曼立牌组合', '/static/product/p21.svg', JSON_ARRAY('/static/product/p21_1.svg'), 160, 1, 12, 98.00, 128.00, 40, 18, 87, 1),

    -- JOJO奇妙冒险 (id=13) - 立牌
    ('JOJO 黄金之风 乔鲁诺 立牌', '20cm 透明亚克力立牌', '/static/product/p22.svg', JSON_ARRAY('/static/product/p22_1.svg'), 147, 1, 13, 58.00, 78.00, 50, 22, 84, 1),
    ('JOJO 替身使者 拍立得卡套', '5张一套，替身使者主题', '/static/product/p23.svg', JSON_ARRAY('/static/product/p23_1.svg'), 147, 1, 13, 45.00, 58.00, 60, 25, 78, 1),

    -- 灵能百分百热血铺 (id=15)
    ('灵能百分百 龙套 100% 形态手办', '15cm 手办，含特效件', '/static/product/p24.svg', JSON_ARRAY('/static/product/p24_1.svg'), 154, 1, 15, 188.00, 238.00, 25, 10, 83, 1),
    ('一拳超人 琦玉老师 毛绒玩偶', '30cm 琦玉老师 1:1 还原毛绒', '/static/product/p25.svg', JSON_ARRAY('/static/product/p25_1.svg'), 148, 1, 15, 138.00, 178.00, 35, 15, 86, 1),

    -- 魔卡少女樱魔法小屋 (id=16)
    ('魔卡少女樱 梦之杖 1:1 道具', '80cm 梦之杖，发光+音效', '/static/product/p26.svg', JSON_ARRAY('/static/product/p26_1.svg'), 151, 1, 16, 388.00, 488.00, 15, 6, 95, 1),
    ('魔卡少女樱 库洛牌 复刻版', '52张全套复刻库洛牌', '/static/product/p27.svg', JSON_ARRAY('/static/product/p27_1.svg'), 151, 1, 16, 158.00, 198.00, 30, 12, 90, 1),

    -- 原神官方旗舰 (id=18)
    ('原神 枫丹 芙宁娜 1:7 手办', '官方正版 1:7 手办', '/static/product/p28.svg', JSON_ARRAY('/static/product/p28_1.svg'), 129, 1, 18, 888.00, 1088.00, 20, 8, 99, 1),
    ('原神 那维莱特 立牌', '20cm 那维莱特透明亚克力立牌', '/static/product/p29.svg', JSON_ARRAY('/static/product/p29_1.svg'), 129, 1, 18, 48.00, 65.00, 60, 25, 93, 1),
    ('原神 派蒙 毛绒玩偶', '20cm 派蒙正版毛绒', '/static/product/p30.svg', JSON_ARRAY('/static/product/p30_1.svg'), 129, 1, 18, 168.00, 218.00, 50, 22, 91, 1),

    -- 明日方舟罗德岛 (id=19)
    ('明日方舟 凯尔希 1:7 手办', '官方正版 1:7 手办', '/static/product/p31.svg', JSON_ARRAY('/static/product/p31_1.svg'), 136, 1, 19, 698.00, 898.00, 15, 6, 96, 1),
    ('明日方舟 博士 徽章套', '6枚一套，博士日常主题', '/static/product/p32.svg', JSON_ARRAY('/static/product/p32_1.svg'), 136, 1, 19, 38.00, 48.00, 80, 35, 82, 1),

    -- 咒术回战涩谷店 (id=20)
    ('咒术回战 五条悟 摘墨镜 海报', 'A1 大尺寸海报', '/static/product/p33.svg', JSON_ARRAY('/static/product/p33_1.svg'), 142, 1, 20, 48.00, 65.00, 50, 20, 90, 1),
    ('电锯人 波奇塔 毛绒玩偶', '25cm 波奇塔 1:1 还原毛绒', '/static/product/p34.svg', JSON_ARRAY('/static/product/p34_1.svg'), 146, 1, 20, 168.00, 218.00, 35, 14, 89, 1),
    ('咒术回战 狱门疆 立体摆件', '20cm 立体摆件，附底座', '/static/product/p35.svg', JSON_ARRAY('/static/product/p35_1.svg'), 142, 1, 20, 128.00, 168.00, 30, 12, 85, 1),

    -- 魔道祖师云梦阁 (id=21)
    ('魔道祖师 魏无羡 鬼笛 陈情立牌', '20cm 透明亚克力立牌', '/static/product/p36.svg', JSON_ARRAY('/static/product/p36_1.svg'), 131, 1, 21, 48.00, 65.00, 60, 25, 90, 1),
    ('天官赐福 谢怜 立牌', '20cm 谢怜花城 双人立牌', '/static/product/p37.svg', JSON_ARRAY('/static/product/p37_1.svg'), 132, 1, 21, 58.00, 78.00, 50, 22, 88, 1),

    -- 鬼灭之刃无限城 (id=22)
    ('鬼灭之刃 祢豆子 1:7 手办', '官方正版 1:7 手办', '/static/product/p38.svg', JSON_ARRAY('/static/product/p38_1.svg'), 141, 1, 22, 698.00, 898.00, 20, 8, 95, 1),
    ('鬼灭之刃 炭治郎 日轮刀 道具', '100cm 道具刀，附刀架', '/static/product/p39.svg', JSON_ARRAY('/static/product/p39_1.svg'), 141, 1, 22, 298.00, 388.00, 25, 10, 88, 1),
    ('鬼灭之刃 嘴平伊之助 毛绒玩偶', '25cm 伊之助猪猪头套毛绒', '/static/product/p40.svg', JSON_ARRAY('/static/product/p40_1.svg'), 141, 1, 22, 138.00, 178.00, 40, 18, 84, 1),

    -- 进击的巨人墙外卖部 (id=24)
    ('进击的巨人 艾伦 巨人化 手办', '18cm 艾伦巨人化手办', '/static/product/p41.svg', JSON_ARRAY('/static/product/p41_1.svg'), 145, 1, 24, 588.00, 788.00, 20, 8, 92, 1),
    ('进击的巨人 兵团徽章', '调查兵团立体徽章，3枚一套', '/static/product/p42.svg', JSON_ARRAY('/static/product/p42_1.svg'), 145, 1, 24, 32.00, 42.00, 80, 35, 78, 1),
    ('进击的巨人 立体书', '32K 立体书，含3D 场景', '/static/product/p43.svg', JSON_ARRAY('/static/product/p43_1.svg'), 145, 1, 24, 198.00, 248.00, 30, 12, 86, 1),

    -- 辉夜大小姐 (id未对应店铺，并入主IP列表，在魔道店补)
    ('辉夜大小姐 藤原千花 拍立得卡', '3寸拍立得风格卡，5张套', '/static/product/p44.svg', JSON_ARRAY('/static/product/p44_1.svg'), 150, 1, 21, 28.00, 38.00, 60, 25, 78, 1),

    -- 间谍过家家 (额外在 喜茶谷子联名店 id=8 售)
    ('间谍过家家 约尔 抱枕', '40cm 约尔正版抱枕', '/static/product/p45.svg', JSON_ARRAY('/static/product/p45_1.svg'), 144, 1, 8, 98.00, 128.00, 50, 20, 88, 1),
    ('间谍过家家 阿妮娅 表情包马克杯', '陶瓷马克杯，含杯垫', '/static/product/p46.svg', JSON_ARRAY('/static/product/p46_1.svg'), 144, 1, 8, 68.00, 88.00, 60, 25, 80, 1),

    -- 蓝色监狱 + 我独自升级 (id=20 咒术店补)
    ('蓝色监狱 凪诚士郎 立牌', '20cm 凪透明亚克力立牌', '/static/product/p47.svg', JSON_ARRAY('/static/product/p47_1.svg'), 153, 1, 20, 48.00, 65.00, 50, 22, 84, 1),
    ('我独自升级 成振宇 影子士兵摆件', '12cm 成振宇 + 影子士兵摆件', '/static/product/p48.svg', JSON_ARRAY('/static/product/p48_1.svg'), 156, 1, 20, 138.00, 178.00, 30, 12, 86, 1),

    -- 三丽鸥补（id=12 奥特曼店补一个三丽鸥挂件）
    ('三丽鸥 卡通杯垫 4枚套', '硅胶杯垫，4款角色', '/static/product/p49.svg', JSON_ARRAY('/static/product/p49_1.svg'), 155, 1, 12, 38.00, 48.00, 80, 35, 75, 1),

    -- 火影补（id=4 动漫星城补鼬）
    ('火影忍者 宇智波鼬 写轮眼徽章', '发光写轮眼徽章，附电池', '/static/product/p50.svg', JSON_ARRAY('/static/product/p50_1.svg'), 140, 1, 4, 28.00, 38.00, 70, 30, 82, 1);
