package com.dimension.square.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dimension.square.common.PageResult;
import com.dimension.square.entity.Product;
import com.dimension.square.entity.Store;
import com.dimension.square.mapper.ProductMapper;
import com.dimension.square.mapper.StoreMapper;
import com.dimension.square.service.StoreService;
import com.dimension.square.util.RedisUtil;
import com.dimension.square.vo.StoreVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 商家服务实现 - 真实 DB 查询 + Redis 缓存
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StoreServiceImpl implements StoreService {

    private final StoreMapper storeMapper;
    private final ProductMapper productMapper;
    private final RedisUtil redisUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 新入驻阈值：30 天内创建的店铺算新入驻 */
    private static final long NEW_STORE_DAYS = 30;

    // ============ 缓存常量 ============
    private static final String CACHE_LIST_PREFIX = "store:list:";
    private static final String CACHE_DETAIL_PREFIX = "store:detail:";
    private static final long LIST_TTL_MIN = 5;
    private static final long DETAIL_TTL_MIN = 30;

    /** 新入驻阈值（运行时计算，避免 static final 类加载时定格） */
    private LocalDateTime newStoreThreshold() {
        return LocalDateTime.now().minusDays(NEW_STORE_DAYS);
    }

    @Override
    public PageResult<StoreVO> list(String keyword, String ipTag, String floor,
                                     String sort, String entry, Integer page, Integer size) {
        log.info("商家列表查询: keyword={}, ipTag={}, floor={}, sort={}, entry={}",
                keyword, ipTag, floor, sort, entry);

        // 1. 读缓存
        String cacheKey = buildListCacheKey(keyword, ipTag, floor, sort, entry, page, size);
        PageResult<StoreVO> cached = readCache(cacheKey, PageResult.class);
        if (cached != null) return cached;

        // 2. 构建 DB 查询
        LambdaQueryWrapper<Store> wrapper = new LambdaQueryWrapper<Store>()
                .eq(Store::getStatus, 1);

        // 关键词
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Store::getName, kw)
                    .or().like(Store::getDescription, kw));
        }
        // 楼层筛选
        if (floor != null && !floor.isEmpty()) {
            wrapper.eq(Store::getFloor, floor);
        }
        // IP 筛选（ip_tags 是 JSON 字符串，用 like 模糊匹配）
        if (ipTag != null && !ipTag.trim().isEmpty()) {
            wrapper.like(Store::getIpTags, ipTag.trim());
        }
        // 快捷入口
        if ("recommended".equals(entry)) {
            wrapper.eq(Store::getIsRecommended, 1);
        } else if ("new".equals(entry)) {
            wrapper.ge(Store::getCreateTime, newStoreThreshold());
        }

        // 排序
        if ("rating".equals(sort)) {
            wrapper.orderByDesc(Store::getRating);
        } else if ("latest".equals(sort)) {
            wrapper.orderByDesc(Store::getCreateTime);
        } else {
            // heat 默认；sales 用 productCount 近似，但需先查商品数，这里仍走热度排序
            // 真正的 sales 排序在内存中按 productCount 重排（已批量查 productCount）
            wrapper.orderByDesc(Store::getHeatScore);
        }

        // 3. DB 分页（MyBatis-Plus Page）
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : size;
        Page<Store> dbPage = new Page<>(p, s);
        Page<Store> resultPage = storeMapper.selectPage(dbPage, wrapper);
        List<Store> stores = resultPage.getRecords();
        long total = resultPage.getTotal();

        // 4. 转 VO
        List<StoreVO> voList = stores.stream().map(this::toVO).collect(Collectors.toList());

        // 5. 批量补 productCount（一次 GROUP BY 查询，避免 N+1）
        fillProductCountBatch(voList);

        // 6. sales 排序：按 productCount 在当前页内重排（DB 无 sales 字段，用商品数近似）
        if ("sales".equals(sort) && voList.size() > 1) {
            voList.sort((a, b) -> (b.getProductCount() == null ? 0 : b.getProductCount())
                    - (a.getProductCount() == null ? 0 : a.getProductCount()));
        }

        PageResult<StoreVO> pageResult = PageResult.of(voList, total, (long) p, (long) s);

        // 7. 写缓存
        writeCache(cacheKey, pageResult, LIST_TTL_MIN);

        return pageResult;
    }

    @Override
    public StoreVO detail(Long id) {
        log.info("商家详情查询: id={}", id);

        // 1. 读缓存
        String cacheKey = CACHE_DETAIL_PREFIX + id;
        StoreVO cached = readCache(cacheKey, StoreVO.class);
        if (cached != null) return cached;

        // 2. 查 DB
        Store store = storeMapper.selectById(id);
        if (store == null) return null;
        // 下架店铺不返回详情
        if (store.getStatus() == null || store.getStatus() != 1) {
            log.info("店铺{}已下架", id);
            return null;
        }

        StoreVO vo = toVO(store);
        // 填充橱窗商品（按热度前 4）+ productCount
        fillHotProducts(vo);
        // 填充 locationLabel
        if (vo.getFloor() != null && vo.getPosition() != null) {
            vo.setLocationLabel(vo.getFloor() + "-" + vo.getPosition());
        }

        // 3. 写缓存
        writeCache(cacheKey, vo, DETAIL_TTL_MIN);

        return vo;
    }

    // ============ 私有方法 ============

    private StoreVO toVO(Store s) {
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
        // isNew 派生：30 天内创建
        vo.setIsNew(s.getCreateTime() != null && s.getCreateTime().isAfter(newStoreThreshold()));
        if (s.getFloor() != null && s.getPosition() != null) {
            vo.setLocationLabel(s.getFloor() + "-" + s.getPosition());
        }
        return vo;
    }

    /** 填充橱窗商品（按 heatScore 前 4）+ productCount */
    private void fillHotProducts(StoreVO vo) {
        if (vo.getId() == null) return;
        List<Product> products = productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getStoreId, vo.getId())
                        .eq(Product::getStatus, 1)
                        .orderByDesc(Product::getHeatScore)
                        .last("LIMIT 4"));
        vo.setHotProductIds(products.stream().map(Product::getId).collect(Collectors.toList()));
        vo.setHotProductCovers(products.stream().map(Product::getCover).collect(Collectors.toList()));
        vo.setProductCount(productMapper.selectCount(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getStoreId, vo.getId())
                        .eq(Product::getStatus, 1)).intValue());
    }

    /** 批量填充 productCount（一次 GROUP BY 查询，避免 N+1） */
    private void fillProductCountBatch(List<StoreVO> voList) {
        if (voList == null || voList.isEmpty()) return;
        List<Long> storeIds = voList.stream()
                .map(StoreVO::getId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
        if (storeIds.isEmpty()) return;

        // 一次查询所有店铺的商品数
        List<Product> all = productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getStatus, 1)
                        .in(Product::getStoreId, storeIds));
        Map<Long, Integer> countMap = new HashMap<>();
        for (Product p : all) {
            countMap.merge(p.getStoreId(), 1, Integer::sum);
        }
        for (StoreVO vo : voList) {
            vo.setProductCount(countMap.getOrDefault(vo.getId(), 0));
        }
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

    // ============ 缓存辅助 ============

    /**
     * 构建列表缓存 key（仅拼非空参数，精简命名）
     * 示例：store:list:p1:s10（第1页默认查询）
     *       store:list:ip:原神:p1:s10（按原神 IP 筛选第1页）
     */
    private String buildListCacheKey(String keyword, String ipTag, String floor, String sort,
                                      String entry, Integer page, Integer size) {
        StringBuilder sb = new StringBuilder(CACHE_LIST_PREFIX);
        if (keyword != null && !keyword.trim().isEmpty()) sb.append("kw:").append(keyword.trim()).append(":");
        if (ipTag != null && !ipTag.trim().isEmpty()) sb.append("ip:").append(ipTag.trim()).append(":");
        if (floor != null && !floor.isEmpty()) sb.append("floor:").append(floor).append(":");
        if (sort != null && !sort.isEmpty() && !"heat".equals(sort)) sb.append("sort:").append(sort).append(":");
        if (entry != null && !entry.isEmpty()) sb.append("entry:").append(entry).append(":");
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
}
