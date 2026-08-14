package com.dimension.square.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dimension.square.common.BizException;
import com.dimension.square.common.PageResult;
import com.dimension.square.common.ResultCode;
import com.dimension.square.dto.SignupReq;
import com.dimension.square.entity.Activity;
import com.dimension.square.entity.ActivityStore;
import com.dimension.square.entity.Product;
import com.dimension.square.entity.Store;
import com.dimension.square.entity.UserActivitySignup;
import com.dimension.square.mapper.ActivityMapper;
import com.dimension.square.mapper.ActivityStoreMapper;
import com.dimension.square.mapper.ProductMapper;
import com.dimension.square.mapper.StoreMapper;
import com.dimension.square.mapper.UserActivitySignupMapper;
import com.dimension.square.service.ActivityService;
import com.dimension.square.service.NotificationService;
import com.dimension.square.util.RedisUtil;
import com.dimension.square.vo.ActivityVO;
import com.dimension.square.vo.ProductVO;
import com.dimension.square.vo.StoreVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 活动服务实现 - 真实 DB 查询 + Redis 缓存
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityServiceImpl implements ActivityService {

    private final ActivityMapper activityMapper;
    private final ActivityStoreMapper activityStoreMapper;
    private final StoreMapper storeMapper;
    private final ProductMapper productMapper;
    private final UserActivitySignupMapper userActivitySignupMapper;
    private final RedisUtil redisUtil;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // ============ 缓存常量 ============
    private static final String CACHE_LIST_PREFIX = "activity:list:";
    private static final String CACHE_DETAIL_PREFIX = "activity:detail:";
    private static final long LIST_TTL_MIN = 5;
    private static final long DETAIL_TTL_MIN = 30;

    @Override
    public PageResult<ActivityVO> list(String type, String keyword, String dates, Long storeId, String sort,
                                        Integer page, Integer size) {
        log.info("活动列表查询: type={}, keyword={}, dates={}, storeId={}, sort={}", type, keyword, dates, storeId, sort);

        // 1. 读缓存
        String cacheKey = buildListCacheKey(type, keyword, dates, storeId, sort, page, size);
        PageResult<ActivityVO> cached = readCache(cacheKey, PageResult.class);
        if (cached != null) return cached;

        // 2. 构建 DB 查询
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<Activity>()
                .eq(Activity::getStatus, 1);

        // 类型筛选
        if (type != null && !type.isEmpty()) {
            wrapper.eq(Activity::getActivityType, type);
        }
        // 关键词搜索（匹配标题或副标题，I22 删除 content 字段后不再搜索 content）
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Activity::getTitle, kw)
                    .or().like(Activity::getSubtitle, kw)
                    .or().like(Activity::getDescription, kw));
        }
        // 日期筛选（多选或关系）：活动时间范围与任一选中日期有交集即命中
        if (dates != null && !dates.trim().isEmpty()) {
            List<LocalDate> parsed = new ArrayList<>();
            for (String s : dates.split(",")) {
                String t = s.trim();
                if (t.isEmpty()) continue;
                try {
                    parsed.add(LocalDate.parse(t));
                } catch (Exception e) {
                    log.warn("日期筛选格式异常, 跳过: {}", t);
                }
            }
            if (!parsed.isEmpty()) {
                wrapper.and(w -> {
                    for (int i = 0; i < parsed.size(); i++) {
                        LocalDate d = parsed.get(i);
                        if (i == 0) {
                            w.le(Activity::getStartTime, d.atTime(23, 59, 59))
                                    .ge(Activity::getEndTime, d.atStartOfDay());
                        } else {
                            w.or().le(Activity::getStartTime, d.atTime(23, 59, 59))
                                    .ge(Activity::getEndTime, d.atStartOfDay());
                        }
                    }
                });
            }
        }
        // 商家关联筛选：反查 activity_store 中包含 storeId 的 activityId
        if (storeId != null) {
            List<ActivityStore> rels = activityStoreMapper.selectList(
                    new LambdaQueryWrapper<ActivityStore>()
                            .eq(ActivityStore::getStoreId, storeId));
            List<Long> activityIds = rels.stream()
                    .map(ActivityStore::getActivityId)
                    .collect(Collectors.toList());
            if (activityIds.isEmpty()) {
                // 该商家无关联活动，直接返回空
                return PageResult.of(List.of(), 0L,
                        page == null ? 1L : page.longValue(),
                        size == null ? 10L : size.longValue());
            }
            wrapper.in(Activity::getId, activityIds);
        }

        // 排序：heat=热度降序（默认），time=开始时间升序，latest=创建时间降序
        if ("time".equalsIgnoreCase(sort)) {
            wrapper.orderByAsc(Activity::getStartTime);
        } else if ("latest".equalsIgnoreCase(sort)) {
            wrapper.orderByDesc(Activity::getCreateTime);
        } else {
            // heat 默认
            wrapper.orderByDesc(Activity::getHeatScore);
        }

        // 3. DB 分页
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : size;
        Page<Activity> dbPage = new Page<>(p, s);
        Page<Activity> resultPage = activityMapper.selectPage(dbPage, wrapper);
        List<Activity> activities = resultPage.getRecords();
        long total = resultPage.getTotal();

        // 4. 转 VO
        List<ActivityVO> voList = activities.stream().map(this::toVO).collect(Collectors.toList());
        voList.forEach(this::fillStatus);

        PageResult<ActivityVO> pageResult = PageResult.of(voList, total, (long) p, (long) s);

        // 5. 写缓存
        writeCache(cacheKey, pageResult, LIST_TTL_MIN);

        return pageResult;
    }

    @Override
    public ActivityVO detail(Long id, Long userId) {
        log.info("活动详情查询: id={}, userId={}", id, userId);

        // 1. 读缓存
        String cacheKey = CACHE_DETAIL_PREFIX + id;
        ActivityVO cached = readCache(cacheKey, ActivityVO.class);
        if (cached != null) return cached;

        // 2. 查 DB
        Activity activity = activityMapper.selectById(id);
        if (activity == null) {
            // 修复 I12：资源不存在抛 404 而非返回 null
            throw new BizException(ResultCode.NOT_FOUND);
        }
        if (activity.getStatus() == null || activity.getStatus() != 1) {
            log.info("活动{}已下架", id);
            throw new BizException(ResultCode.RESOURCE_OFFLINE, "活动已下架");
        }

        ActivityVO vo = toVO(activity);
        fillStatus(vo);

        // 3. 填充关联数据
        fillStoreIds(vo);
        fillStores(vo);
        fillActivityProducts(vo);

        // 4. 写缓存
        writeCache(cacheKey, vo, DETAIL_TTL_MIN);

        return vo;
    }

    @Override
    public List<String> listActivityDates() {
        log.info("查询所有有效活动日期集合");
        // 查所有有效活动的 start_time ~ end_time，展开为日期集合
        List<Activity> activities = activityMapper.selectList(
                new LambdaQueryWrapper<Activity>()
                        .eq(Activity::getStatus, 1)
                        .isNotNull(Activity::getStartTime)
                        .isNotNull(Activity::getEndTime));
        Set<String> dateSet = new java.util.TreeSet<>();
        for (Activity a : activities) {
            LocalDate start = a.getStartTime().toLocalDate();
            LocalDate end = a.getEndTime().toLocalDate();
            for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
                dateSet.add(d.toString());
            }
        }
        return new ArrayList<>(dateSet);
    }

    // ============ 私有方法 ============

    private ActivityVO toVO(Activity a) {
        ActivityVO vo = new ActivityVO();
        vo.setId(a.getId());
        vo.setTitle(a.getTitle());
        vo.setSubtitle(a.getSubtitle());
        vo.setCover(a.getCover());
        vo.setType(a.getActivityType());
        vo.setTotalLimit(a.getTotalLimit());
        vo.setSignupCount(a.getSignupCount());
        vo.setStartTime(a.getStartTime());
        vo.setEndTime(a.getEndTime());
        vo.setLocation(a.getLocation());
        vo.setOrganizer(a.getOrganizer());
        vo.setHeatScore(a.getHeatScore());
        vo.setCreateTime(a.getCreateTime());
        vo.setDescription(a.getDescription());
        vo.setImages(parseJsonList(a.getImages()));
        vo.setTags(parseJsonList(a.getTags()));
        // ipName 从 tags[0] 派生（DB 无 ip_name 字段）
        List<String> tags = vo.getTags();
        if (tags != null && !tags.isEmpty()) {
            vo.setIpName(tags.get(0));
        }
        return vo;
    }

    /**
     * 根据当前时间计算活动状态
     * ongoing-进行中 / upcoming-即将开始 / ended-已结束
     */
    private void fillStatus(ActivityVO activity) {
        LocalDateTime now = LocalDateTime.now();
        if (activity.getEndTime() != null && now.isAfter(activity.getEndTime())) {
            activity.setStatus("ended");
        } else if (activity.getStartTime() != null && now.isBefore(activity.getStartTime())) {
            activity.setStatus("upcoming");
        } else {
            activity.setStatus("ongoing");
        }
    }

    /** 填充关联商家 ID 列表（查 activity_store 中间表） */
    private void fillStoreIds(ActivityVO vo) {
        if (vo.getId() == null) return;
        List<ActivityStore> rels = activityStoreMapper.selectList(
                new LambdaQueryWrapper<ActivityStore>()
                        .eq(ActivityStore::getActivityId, vo.getId()));
        vo.setStoreIds(rels.stream()
                .map(ActivityStore::getStoreId)
                .collect(Collectors.toList()));
    }

    /**
     * 填充参与商家列表（根据 storeIds 批量查 store）
     */
    private void fillStores(ActivityVO activity) {
        if (activity == null || activity.getStoreIds() == null || activity.getStoreIds().isEmpty()) {
            if (activity != null) activity.setStores(new ArrayList<>());
            return;
        }
        List<Store> stores = storeMapper.selectBatchIds(activity.getStoreIds());
        List<StoreVO> storeVOs = stores.stream()
                .filter(s -> s.getStatus() != null && s.getStatus() == 1)
                .map(this::storeToVO)
                .collect(Collectors.toList());
        activity.setStores(storeVOs);
    }

    /**
     * 填充活动关联商品
     * 仅市集/快闪/签售类型活动展示，按关联商家商品 heatScore 降序取前 4
     */
    private void fillActivityProducts(ActivityVO activity) {
        if (activity == null) {
            return;
        }
        String type = activity.getType();
        if (!"市集".equals(type) && !"快闪".equals(type) && !"签售".equals(type)) {
            activity.setActivityProducts(new ArrayList<>());
            return;
        }
        if (activity.getStoreIds() == null || activity.getStoreIds().isEmpty()) {
            activity.setActivityProducts(new ArrayList<>());
            return;
        }
        List<Product> products = productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .in(Product::getStoreId, activity.getStoreIds())
                        .eq(Product::getStatus, 1)
                        .orderByDesc(Product::getHeatScore)
                        .last("LIMIT 4"));
        List<ProductVO> productVOs = products.stream()
                .map(this::productToVO)
                .collect(Collectors.toList());
        activity.setActivityProducts(productVOs);
    }

    private StoreVO storeToVO(Store s) {
        StoreVO vo = new StoreVO();
        vo.setId(s.getId());
        vo.setName(s.getName());
        vo.setLogo(s.getLogo());
        vo.setBanner(s.getBanner());
        vo.setDescription(s.getDescription());
        vo.setAddress(s.getAddress());
        vo.setPhone(s.getPhone());
        vo.setBusinessHours(s.getBusinessHours());
        vo.setFloor(s.getFloor());
        vo.setPosition(s.getPosition());
        vo.setRating(s.getRating() != null ? s.getRating().doubleValue() : null);
        vo.setHeatScore(s.getHeatScore());
        vo.setIpTags(parseJsonList(s.getIpTags()));
        vo.setIsRecommended(s.getIsRecommended() != null && s.getIsRecommended() == 1);
        vo.setCreateTime(s.getCreateTime());
        if (s.getFloor() != null && s.getPosition() != null) {
            vo.setLocationLabel(s.getFloor() + "-" + s.getPosition());
        }
        return vo;
    }

    private ProductVO productToVO(Product p) {
        ProductVO vo = new ProductVO();
        vo.setId(p.getId());
        vo.setName(p.getName());
        vo.setDescription(p.getDescription());
        vo.setCover(p.getCover());
        vo.setImages(parseJsonList(p.getImages()));
        vo.setStoreId(p.getStoreId());
        vo.setPrice(p.getPrice());
        vo.setOriginalPrice(p.getOriginalPrice());
        vo.setStock(p.getStock());
        vo.setSales(p.getSaleCount());
        vo.setHeatScore(p.getHeatScore());
        vo.setCreateTime(p.getCreateTime());
        return vo;
    }

    private List<String> parseJsonList(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            List<String> list = objectMapper.readValue(json, new TypeReference<List<String>>() {});
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    // ============ 报名相关 ============

    @Override
    @Transactional
    public void signup(Long id, Long userId, SignupReq req) {
        log.info("用户{}报名活动{}, dates={}", userId, id, req == null ? null : req.getDates());

        UserActivitySignup exist = userActivitySignupMapper.selectOne(
                new LambdaQueryWrapper<UserActivitySignup>()
                        .eq(UserActivitySignup::getUserId, userId)
                        .eq(UserActivitySignup::getActivityId, id));

        List<String> mergedDates = mergeDates(exist == null ? null : exist.getSignupDates(),
                req == null ? null : req.getDates());
        String datesJson = toJson(mergedDates);

        if (exist == null) {
            UserActivitySignup signup = new UserActivitySignup();
            signup.setUserId(userId);
            signup.setActivityId(id);
            signup.setSignupDates(datesJson);
            userActivitySignupMapper.insert(signup);
            // 报名计数 +1
            activityMapper.updateSignupCount(id, 1);
            // 报名成功通知（仅首次报名触发，合并预约日期不重复通知）
            Activity activity = activityMapper.selectById(id);
            notificationService.notifySignup(userId, activity);
        } else {
            UserActivitySignup upd = new UserActivitySignup();
            upd.setId(exist.getId());
            upd.setSignupDates(datesJson);
            userActivitySignupMapper.updateById(upd);
        }

        // 清除活动详情缓存（signup_count 变化）
        evictDetailCache(id);
    }

    /**
     * 修复 B6：查询当前用户对某活动的预约日期
     */
    @Override
    public List<String> getSignupDates(Long id, Long userId) {
        log.info("查询用户{}对活动{}的预约日期", userId, id);
        UserActivitySignup exist = userActivitySignupMapper.selectOne(
                new LambdaQueryWrapper<UserActivitySignup>()
                        .eq(UserActivitySignup::getUserId, userId)
                        .eq(UserActivitySignup::getActivityId, id));
        if (exist == null || exist.getSignupDates() == null || exist.getSignupDates().isBlank()) {
            return Collections.emptyList();
        }
        return parseJsonList(exist.getSignupDates());
    }

    /**
     * 修复 B6/I1：取消活动报名
     * - dates 为 null 或空：删除整条报名记录，signup_count-1
     * - dates 非空：仅移除指定日期，剩余日期保留；若移除后无剩余则删除记录并 -1
     * 事务保证原子，清详情缓存
     */
    @Override
    @Transactional
    public void cancelSignup(Long id, Long userId, List<String> dates) {
        log.info("用户{}取消活动{}报名, dates={}", userId, id, dates);
        UserActivitySignup exist = userActivitySignupMapper.selectOne(
                new LambdaQueryWrapper<UserActivitySignup>()
                        .eq(UserActivitySignup::getUserId, userId)
                        .eq(UserActivitySignup::getActivityId, id));
        if (exist == null) {
            return;
        }

        // 全量取消：直接删除整条记录并 -1
        if (dates == null || dates.isEmpty()) {
            userActivitySignupMapper.deleteById(exist.getId());
            activityMapper.updateSignupCount(id, -1);
            evictDetailCache(id);
            Activity activity = activityMapper.selectById(id);
            notificationService.notifySignupCancel(userId, activity);
            return;
        }

        // 部分取消：从已报名日期中移除指定日期
        List<String> booked = parseJsonList(exist.getSignupDates());
        Set<String> toCancel = new LinkedHashSet<>(dates);
        List<String> remaining = booked.stream().filter(d -> !toCancel.contains(d)).collect(Collectors.toList());

        if (remaining.isEmpty()) {
            // 移除后无剩余，等同全量取消
            userActivitySignupMapper.deleteById(exist.getId());
            activityMapper.updateSignupCount(id, -1);
        } else {
            // 仅更新剩余日期
            UserActivitySignup upd = new UserActivitySignup();
            upd.setId(exist.getId());
            upd.setSignupDates(toJson(remaining));
            userActivitySignupMapper.updateById(upd);
        }
        evictDetailCache(id);
        Activity activity = activityMapper.selectById(id);
        notificationService.notifySignupCancel(userId, activity);
    }

    /** 合并新旧预约日期，去重并按字符串升序排列 */
    private List<String> mergeDates(String oldJson, List<String> newList) {
        Set<String> set = new LinkedHashSet<>();
        if (oldJson != null && !oldJson.isBlank()) {
            try {
                List<String> oldList = objectMapper.readValue(oldJson, new TypeReference<List<String>>() {});
                if (oldList != null) set.addAll(oldList);
            } catch (Exception e) {
                log.warn("解析旧 signup_dates 失败: {}", oldJson, e);
            }
        }
        if (newList != null) set.addAll(newList);
        return set.stream().sorted().collect(Collectors.toList());
    }

    private String toJson(List<String> dates) {
        if (dates == null || dates.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(dates);
        } catch (Exception e) {
            log.warn("序列化 signup_dates 失败", e);
            return null;
        }
    }

    // ============ 缓存辅助 ============

    /**
     * 构建列表缓存 key（仅拼非空参数，精简命名）
     * 示例：activity:list:p1:s10
     *       activity:list:type:快闪:p1:s10
     */
    private String buildListCacheKey(String type, String keyword, String dates, Long storeId, String sort,
                                      Integer page, Integer size) {
        StringBuilder sb = new StringBuilder(CACHE_LIST_PREFIX);
        if (type != null && !type.isEmpty()) sb.append("type:").append(type).append(":");
        if (keyword != null && !keyword.trim().isEmpty()) sb.append("kw:").append(keyword.trim()).append(":");
        if (dates != null && !dates.trim().isEmpty()) sb.append("dates:").append(dates.trim()).append(":");
        if (storeId != null) sb.append("store:").append(storeId).append(":");
        if (sort != null && !sort.isEmpty() && !"heat".equalsIgnoreCase(sort)) sb.append("sort:").append(sort).append(":");
        sb.append("p").append(page == null ? 1 : page).append(":s").append(size == null ? 10 : size);
        return sb.toString();
    }

    private <T> T readCache(String key, Class<T> clazz) {
        try {
            Object val = redisUtil.get(key);
            if (val == null) return null;
            if (clazz.isInstance(val)) {
                return clazz.cast(val);
            }
            String json = com.alibaba.fastjson2.JSON.toJSONString(val);
            return com.alibaba.fastjson2.JSON.parseObject(json, clazz);
        } catch (Exception e) {
            log.warn("缓存读取失败, key={}", key, e);
            return null;
        }
    }

    private void writeCache(String key, Object value, long ttlMinutes) {
        try {
            redisUtil.set(key, value, ttlMinutes, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("缓存写入失败, key={}", key, e);
        }
    }

    private void evictDetailCache(Long id) {
        try {
            redisUtil.delete(CACHE_DETAIL_PREFIX + id);
        } catch (Exception e) {
            log.warn("缓存清除失败, key={}", CACHE_DETAIL_PREFIX + id, e);
        }
    }
}
