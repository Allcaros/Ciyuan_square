package com.dimension.square.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dimension.square.common.PageResult;
import com.dimension.square.entity.Activity;
import com.dimension.square.entity.Banner;
import com.dimension.square.entity.News;
import com.dimension.square.mapper.ActivityMapper;
import com.dimension.square.mapper.BannerMapper;
import com.dimension.square.mapper.NewsMapper;
import com.dimension.square.service.ActivityService;
import com.dimension.square.service.ProductService;
import com.dimension.square.service.RecommendService;
import com.dimension.square.service.StoreService;
import com.dimension.square.util.RedisUtil;
import com.dimension.square.vo.ActivityVO;
import com.dimension.square.vo.BannerVO;
import com.dimension.square.vo.HomeRecommendVO;
import com.dimension.square.vo.NewsVO;
import com.dimension.square.vo.ProductVO;
import com.dimension.square.vo.StoreVO;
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
 * 首页推荐服务实现 - 聚合 DB 查询 + Redis 缓存
 *
 * 聚合 banner / news / 活动 / 商品 / 商家 五类数据，
 * 通过调用各业务 Service 走各自的 DB 查询与缓存，
 * 首页整体结果再叠加一层 Redis 缓存（5min）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendServiceImpl implements RecommendService {

    private final BannerMapper bannerMapper;
    private final NewsMapper newsMapper;
    private final ActivityMapper activityMapper;
    private final ActivityService activityService;
    private final ProductService productService;
    private final StoreService storeService;
    private final RedisUtil redisUtil;

    // ============ 缓存常量 ============
    private static final String CACHE_HOME_KEY = "recommend:home:base";
    private static final long HOME_TTL_MIN = 5;

    @Override
    public HomeRecommendVO home(Long userId) {
        log.info("首页推荐聚合查询: userId={}", userId);

        // 1. 读缓存（整体结果缓存）
        HomeRecommendVO cached = readCache(CACHE_HOME_KEY, HomeRecommendVO.class);
        if (cached != null) return cached;

        // 2. 聚合查询
        HomeRecommendVO vo = new HomeRecommendVO();

        // 2.1 Banner 轮播（按 sort_order 升序）
        vo.setBanners(loadBanners());

        // 2.2 资讯快报（按 sort_order 升序）
        vo.setNews(loadNews());

        // 2.3 热门活动（按热度降序取前 6）
        vo.setHotActivities(loadHotActivities());

        // 2.4 推荐谷子（按热度降序取前 8）
        vo.setHotProducts(loadHotProducts());

        // 2.5 推荐商家（推荐标记 + 热度降序取前 4）
        vo.setRecommendedStores(loadRecommendedStores());

        // 3. 写缓存
        writeCache(CACHE_HOME_KEY, vo, HOME_TTL_MIN);

        return vo;
    }

    // ============ 数据加载方法 ============

    /**
     * 加载 Banner 轮播图（status=1）
     * 方案 A：自动过滤已过期活动
     * - link_type=activity 的 banner 关联活动 end_time 过滤
     * - 排序：进行中 > 即将开始 > 已结束(理论上已被过滤)
     * - 已结束活动的 banner 自动隐藏，活动时间改了 5min 缓存过期后自动生效
     */
    private List<BannerVO> loadBanners() {
        List<Banner> banners = bannerMapper.selectList(
                new LambdaQueryWrapper<Banner>()
                        .eq(Banner::getStatus, 1)
                        .orderByAsc(Banner::getSortOrder));
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        List<BannerVO> ongoing = new ArrayList<>();
        List<BannerVO> upcoming = new ArrayList<>();
        List<BannerVO> others = new ArrayList<>();
        for (Banner b : banners) {
            BannerVO vo = toBannerVO(b);
            // 活动类型 banner 检查 end_time,已结束的跳过
            if ("activity".equals(b.getLinkType()) && b.getTargetId() != null) {
                try {
                    Activity act = activityMapper.selectById(b.getTargetId());
                    if (act == null || act.getEndTime() == null || act.getEndTime().isBefore(now)) {
                        continue; // 活动已结束或不存在,跳过
                    }
                    if (act.getStartTime() != null && act.getStartTime().isAfter(now)) {
                        upcoming.add(vo);
                    } else {
                        ongoing.add(vo);
                    }
                } catch (Exception e) {
                    log.warn("Banner 关联活动查询失败 bannerId={} targetId={}", b.getId(), b.getTargetId(), e);
                    others.add(vo);
                }
            } else {
                others.add(vo);
            }
        }
        // 合并：进行中 > 即将开始 > 其他
        List<BannerVO> result = new ArrayList<>(ongoing.size() + upcoming.size() + others.size());
        result.addAll(ongoing);
        result.addAll(upcoming);
        result.addAll(others);
        return result;
    }

    /** 加载资讯快报（status=1，按 sort_order 升序） */
    private List<Map<String, Object>> loadNews() {
        List<News> newsList = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, 1)
                        .orderByAsc(News::getSortOrder));
        List<Map<String, Object>> result = new ArrayList<>();
        for (News n : newsList) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", n.getId());
            item.put("text", n.getTitle());
            item.put("title", n.getTitle());
            item.put("linkType", n.getLinkType());
            item.put("targetId", n.getTargetId());
            result.add(item);
        }
        return result;
    }

    /** 加载热门活动（按热度降序取前 6） */
    private List<ActivityVO> loadHotActivities() {
        PageResult<ActivityVO> page = activityService.list(
                null, null, null, null, "heat", 1, 6);
        return page.getRecords();
    }

    /** 加载推荐谷子（按热度降序取前 8） */
    private List<ProductVO> loadHotProducts() {
        PageResult<ProductVO> page = productService.list(
                null, null, null, null, null, null, null, null, 1, 8);
        return page.getRecords();
    }

    /** 加载推荐商家（推荐标记 + 热度降序取前 4） */
    private List<StoreVO> loadRecommendedStores() {
        PageResult<StoreVO> page = storeService.list(
                null, null, null, null, "recommended", 1, 4);
        return page.getRecords();
    }

    // ============ 转换方法 ============

    private BannerVO toBannerVO(Banner b) {
        BannerVO vo = new BannerVO();
        vo.setId(b.getId());
        vo.setTitle(b.getTitle());
        vo.setCover(b.getCover());
        // 兼容前端字段：image = cover，type = linkType，link = linkUrl
        vo.setImage(b.getCover());
        vo.setType(b.getLinkType());
        vo.setLink(b.getLinkUrl());
        vo.setTargetId(b.getTargetId());
        vo.setSortOrder(b.getSortOrder());
        return vo;
    }

    // ============ 缓存辅助 ============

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
