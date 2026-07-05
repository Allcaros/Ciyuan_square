package com.dimension.square.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dimension.square.common.PageResult;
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
import com.dimension.square.util.RedisUtil;
import com.dimension.square.vo.ActivityVO;
import com.dimension.square.vo.ProductVO;
import com.dimension.square.vo.RelatedItemVO;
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
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 活动服务实现 - 真实 DB 查询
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
    private final ObjectMapper objectMapper = new ObjectMapper();

    // 缓存 key 前缀与 TTL
    private static final String CACHE_LIST_PREFIX = "activity:list:";
    private static final String CACHE_DETAIL_PREFIX = "activity:detail:";
    private static final String CACHE_DATES_KEY = "activity:dates";
    private static final long LIST_TTL_MIN = 5;
    private static final long DETAIL_TTL_MIN = 30;
    private static final long DATES_TTL_MIN = 60;

    @Override
    public PageResult<ActivityVO> list(String type, String keyword, String date, Long storeId, String sort,
                                        Integer page, Integer size) {
        log.info("活动列表查询: type={}, keyword={}, date={}, storeId={}, sort={}, page={}, size={}",
                type, keyword, date, storeId, sort, page, size);

        // 缓存读取
        String cacheKey = buildListCacheKey(type, keyword, date, storeId, sort, page, size);
        PageResult<ActivityVO> cached = readCache(cacheKey, PageResult.class);
        if (cached != null) {
            return cached;
        }

        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<Activity>()
                .eq(Activity::getStatus, 1);

        // 类型筛选
        if (type != null && !type.isEmpty()) {
            wrapper.eq(Activity::getActivityType, type);
        }
        // 关键词搜索（标题/副标题/主办方/活动地点）
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Activity::getTitle, kw)
                    .or().like(Activity::getSubtitle, kw)
                    .or().like(Activity::getOrganizer, kw)
                    .or().like(Activity::getLocation, kw));
        }

        // 排序：heat-热度(默认) / time-时间优先 / latest-最新发布
        String sortKey = sort == null || sort.isBlank() ? "heat" : sort;
        switch (sortKey) {
            case "time":
                wrapper.orderByAsc(Activity::getStartTime);
                break;
            case "latest":
                wrapper.orderByDesc(Activity::getCreateTime);
                break;
            case "heat":
            default:
                wrapper.orderByDesc(Activity::getHeatScore);
                break;
        }

        List<Activity> activities = activityMapper.selectList(wrapper);
        List<ActivityVO> all = activities.stream().map(this::toVO).collect(Collectors.toList());
        all.forEach(this::fillStatus);

        // 日期筛选
        if (date != null && !date.isEmpty()) {
            try {
                LocalDate selected = LocalDate.parse(date);
                all = all.stream()
                        .filter(a -> {
                            if (a.getStartTime() == null || a.getEndTime() == null) return false;
                            LocalDate start = a.getStartTime().toLocalDate();
                            LocalDate end = a.getEndTime().toLocalDate();
                            return !selected.isBefore(start) && !selected.isAfter(end);
                        })
                        .collect(Collectors.toList());
            } catch (Exception e) {
                log.warn("日期筛选格式异常，date={}", date, e);
            }
        }

        // 商家关联筛选：通过 activity_store 反查
        if (storeId != null) {
            List<Long> activityIds = activityStoreMapper.selectList(
                    new LambdaQueryWrapper<ActivityStore>().eq(ActivityStore::getStoreId, storeId))
                    .stream().map(ActivityStore::getActivityId).collect(Collectors.toList());
            if (activityIds.isEmpty()) {
                all = List.of();
            } else {
                Set<Long> idSet = new LinkedHashSet<>(activityIds);
                all = all.stream().filter(a -> idSet.contains(a.getId())).collect(Collectors.toList());
            }
        }

        // 手动分页
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : size;
        int total = all.size();
        int fromIndex = (p - 1) * s;
        int toIndex = Math.min(fromIndex + s, total);
        List<ActivityVO> pageList = fromIndex < total
                ? all.subList(fromIndex, toIndex)
                : List.of();

        PageResult<ActivityVO> result = PageResult.of(pageList, total, (long) p, (long) s);
        writeCache(cacheKey, result, LIST_TTL_MIN);
        return result;
    }

    @Override
    public ActivityVO detail(Long id, Long userId) {
        log.info("活动详情查询: id={}, userId={}", id, userId);
        // 缓存读取
        String cacheKey = CACHE_DETAIL_PREFIX + id;
        ActivityVO cached = readCache(cacheKey, ActivityVO.class);
        if (cached != null) {
            return cached;
        }
        Activity activity = activityMapper.selectById(id);
        if (activity == null) {
            return null;
        }
        ActivityVO vo = toVO(activity);
        fillStatus(vo);
        // 填充关联商家（同时推导 ipName）
        fillStores(vo);
        // 填充活动关联商品（仅市集/快闪/签售类型）
        fillActivityProducts(vo);
        // 填充相关推荐（同类型活动 + 同 IP 商品）
        fillRelatedItems(vo);
        writeCache(cacheKey, vo, DETAIL_TTL_MIN);
        return vo;
    }

    @Override
    public java.util.List<String> activityDates() {
        // 缓存读取
        List<String> cached = readCache(CACHE_DATES_KEY, List.class);
        if (cached != null) {
            return cached;
        }
        List<Activity> activities = activityMapper.selectList(
                new LambdaQueryWrapper<Activity>()
                        .eq(Activity::getStatus, 1)
                        .select(Activity::getStartTime, Activity::getEndTime));
        Set<String> dates = new LinkedHashSet<>();
        for (Activity a : activities) {
            if (a.getStartTime() == null || a.getEndTime() == null) continue;
            LocalDate start = a.getStartTime().toLocalDate();
            LocalDate end = a.getEndTime().toLocalDate();
            for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
                dates.add(d.toString());
            }
        }
        List<String> result = new ArrayList<>(dates);
        writeCache(CACHE_DATES_KEY, result, DATES_TTL_MIN);
        return result;
    }

    @Override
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
        } else {
            UserActivitySignup upd = new UserActivitySignup();
            upd.setId(exist.getId());
            upd.setSignupDates(datesJson);
            userActivitySignupMapper.updateById(upd);
        }
        // 同步更新 activity.signup_count（实时统计 user_activity_signup 表）
        updateSignupCount(id);
        // 报名后失效详情 + 列表缓存（signupCount 已变）
        evictCache(CACHE_DETAIL_PREFIX + id);
        evictListCaches();
    }

    /** 实时统计并更新 activity.signup_count */
    private void updateSignupCount(Long activityId) {
        Long count = userActivitySignupMapper.selectCount(
                new LambdaQueryWrapper<UserActivitySignup>()
                        .eq(UserActivitySignup::getActivityId, activityId));
        Activity upd = new Activity();
        upd.setId(activityId);
        upd.setSignupCount(count == null ? 0 : count.intValue());
        activityMapper.updateById(upd);
    }

    @Override
    public void cancelSignup(Long id, Long userId, java.util.List<String> dates) {
        log.info("用户{}取消活动{}报名, dates={}", userId, id, dates);
        UserActivitySignup exist = userActivitySignupMapper.selectOne(
                new LambdaQueryWrapper<UserActivitySignup>()
                        .eq(UserActivitySignup::getUserId, userId)
                        .eq(UserActivitySignup::getActivityId, id));
        if (exist == null) {
            return;
        }
        if (dates == null || dates.isEmpty()) {
            // 取消整个报名
            userActivitySignupMapper.deleteById(exist.getId());
        } else {
            // 取消特定日期
            List<String> remaining = mergeDates(exist.getSignupDates(), null);
            remaining.removeAll(dates);
            if (remaining.isEmpty()) {
                userActivitySignupMapper.deleteById(exist.getId());
            } else {
                UserActivitySignup upd = new UserActivitySignup();
                upd.setId(exist.getId());
                upd.setSignupDates(toJson(remaining));
                userActivitySignupMapper.updateById(upd);
            }
        }
        // 同步更新 activity.signup_count
        updateSignupCount(id);
        // 失效详情 + 列表缓存（signupCount 已变）
        evictCache(CACHE_DETAIL_PREFIX + id);
        evictListCaches();
    }

    @Override
    public java.util.List<String> getSignupDates(Long id, Long userId) {
        if (userId == null) return java.util.Collections.emptyList();
        UserActivitySignup exist = userActivitySignupMapper.selectOne(
                new LambdaQueryWrapper<UserActivitySignup>()
                        .eq(UserActivitySignup::getUserId, userId)
                        .eq(UserActivitySignup::getActivityId, id));
        return exist == null ? java.util.Collections.emptyList() : mergeDates(exist.getSignupDates(), null);
    }

    // ============ 私有方法 ============

    /**
     * 构建列表缓存 key（仅拼非空参数，精简命名）
     * 示例：activity:list:p1（第1页默认查询）
     *       activity:list:type:快闪:p1（快闪类型第1页）
     *       activity:list:kw:原神:sort:latest:p1（搜索原神+最新排序第1页）
     */
    private String buildListCacheKey(String type, String keyword, String date, Long storeId, String sort,
                                     Integer page, Integer size) {
        StringBuilder sb = new StringBuilder(CACHE_LIST_PREFIX);
        if (type != null && !type.isEmpty()) sb.append("type:").append(type).append(":");
        if (keyword != null && !keyword.trim().isEmpty()) sb.append("kw:").append(keyword.trim()).append(":");
        if (date != null && !date.isEmpty()) sb.append("date:").append(date).append(":");
        if (storeId != null) sb.append("store:").append(storeId).append(":");
        if (sort != null && !sort.isEmpty() && !"heat".equals(sort)) sb.append("sort:").append(sort).append(":");
        sb.append("p").append(page == null ? 1 : page).append(":s").append(size == null ? 10 : size);
        return sb.toString();
    }

    /**
     * 读缓存（用 FastJSON 反序列化，兼容 LocalDateTime）
     */
    private <T> T readCache(String key, Class<T> clazz) {
        try {
            Object val = redisUtil.get(key);
            if (val == null) return null;
            if (clazz.isInstance(val)) {
                return clazz.cast(val);
            }
            // FastJSON 序列化的对象 → 用 FastJSON 反序列化（兼容 LocalDateTime）
            String json = com.alibaba.fastjson2.JSON.toJSONString(val);
            return com.alibaba.fastjson2.JSON.parseObject(json, clazz);
        } catch (Exception e) {
            log.warn("缓存读取失败, key={}", key, e);
            return null;
        }
    }

    /** 写缓存（失败不影响主流程） */
    private void writeCache(String key, Object value, long ttlMinutes) {
        try {
            redisUtil.set(key, value, ttlMinutes, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("缓存写入失败, key={}", key, e);
        }
    }

    /** 失效缓存 */
    private void evictCache(String key) {
        try {
            redisUtil.delete(key);
        } catch (Exception e) {
            log.warn("缓存失效失败, key={}", key, e);
        }
    }

    /** 失效所有活动列表缓存（signupCount 变动后保持列表/详情一致） */
    private void evictListCaches() {
        try {
            java.util.Set<String> keys = redisUtil.keys(CACHE_LIST_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redisUtil.delete(keys);
            }
        } catch (Exception e) {
            log.warn("失效列表缓存失败", e);
        }
    }

    private ActivityVO toVO(Activity a) {
        ActivityVO vo = new ActivityVO();
        vo.setId(a.getId());
        vo.setTitle(a.getTitle());
        vo.setSubtitle(a.getSubtitle());
        vo.setCover(a.getCover());
        vo.setType(a.getActivityType());
        vo.setStartTime(a.getStartTime());
        vo.setEndTime(a.getEndTime());
        vo.setLocation(a.getLocation());
        vo.setOrganizer(a.getOrganizer());
        vo.setHeatScore(a.getHeatScore());
        vo.setCreateTime(a.getCreateTime());
        vo.setSignupCount(a.getSignupCount());
        vo.setTotalLimit(a.getTotalLimit());
        vo.setDescription(a.getDescription());
        vo.setImages(parseJsonList(a.getImages()));
        vo.setTags(parseJsonList(a.getTags()));
        // ipName：从关联商家的 ip_tags 推导（列表不查，详情查）
        return vo;
    }

    private void fillStatus(ActivityVO vo) {
        LocalDateTime now = LocalDateTime.now();
        if (vo.getEndTime() != null && now.isAfter(vo.getEndTime())) {
            vo.setStatus("ended");
        } else if (vo.getStartTime() != null && now.isBefore(vo.getStartTime())) {
            vo.setStatus("upcoming");
        } else {
            vo.setStatus("ongoing");
        }
    }

    private void fillStores(ActivityVO vo) {
        if (vo == null) return;
        List<ActivityStore> rels = activityStoreMapper.selectList(
                new LambdaQueryWrapper<ActivityStore>().eq(ActivityStore::getActivityId, vo.getId()));
        if (rels.isEmpty()) {
            vo.setStoreIds(new ArrayList<>());
            vo.setStores(new ArrayList<>());
            return;
        }
        List<Long> storeIds = rels.stream().map(ActivityStore::getStoreId).collect(Collectors.toList());
        vo.setStoreIds(storeIds);
        List<Store> stores = storeMapper.selectBatchIds(storeIds);
        vo.setStores(stores.stream().map(this::storeToVO).collect(Collectors.toList()));
        // ipName：取第一个商家的第一个 ip_tag
        for (Store s : stores) {
            List<String> tags = parseJsonList(s.getIpTags());
            if (tags != null && !tags.isEmpty()) {
                vo.setIpName(tags.get(0));
                break;
            }
        }
    }

    private void fillActivityProducts(ActivityVO vo) {
        if (vo == null) return;
        String type = vo.getType();
        if (!"市集".equals(type) && !"快闪".equals(type) && !"签售".equals(type)) {
            vo.setActivityProducts(new ArrayList<>());
            return;
        }
        if (vo.getStoreIds() == null || vo.getStoreIds().isEmpty()) {
            vo.setActivityProducts(new ArrayList<>());
            return;
        }
        List<Product> products = productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .in(Product::getStoreId, vo.getStoreIds())
                        .eq(Product::getStatus, 1)
                        .orderByDesc(Product::getHeatScore)
                        .last("LIMIT 4"));
        vo.setActivityProducts(products.stream().map(this::productToVO).collect(Collectors.toList()));
    }

    /**
     * 填充相关推荐：同类型活动（排除当前），按热度降序取 4 条
     */
    private void fillRelatedItems(ActivityVO vo) {
        if (vo == null || vo.getType() == null) {
            vo.setRelatedItems(new ArrayList<>());
            return;
        }
        List<Activity> related = activityMapper.selectList(
                new LambdaQueryWrapper<Activity>()
                        .eq(Activity::getStatus, 1)
                        .eq(Activity::getActivityType, vo.getType())
                        .ne(Activity::getId, vo.getId())
                        .orderByDesc(Activity::getHeatScore)
                        .last("LIMIT 4"));
        List<RelatedItemVO> items = related.stream().map(a -> {
            RelatedItemVO item = new RelatedItemVO();
            item.setId(a.getId());
            item.setTitle(a.getTitle());
            item.setCover(a.getCover());
            item.setType("activity");
            return item;
        }).collect(Collectors.toList());
        vo.setRelatedItems(items);
    }

    /** 简版 StoreVO（活动详情中的商家列表） */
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
        return vo;
    }

    /** 简版 ProductVO（活动关联商品） */
    private ProductVO productToVO(Product p) {
        ProductVO vo = new ProductVO();
        vo.setId(p.getId());
        vo.setName(p.getName());
        vo.setDescription(p.getDescription());
        vo.setCover(p.getCover());
        vo.setImages(parseJsonList(p.getImages()));
        vo.setIpId(p.getIpId());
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
}
