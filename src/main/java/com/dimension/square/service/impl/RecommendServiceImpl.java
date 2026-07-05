package com.dimension.square.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dimension.square.entity.Activity;
import com.dimension.square.entity.Banner;
import com.dimension.square.entity.News;
import com.dimension.square.entity.Product;
import com.dimension.square.entity.Store;
import com.dimension.square.mapper.ActivityMapper;
import com.dimension.square.mapper.BannerMapper;
import com.dimension.square.mapper.IpMapper;
import com.dimension.square.mapper.NewsMapper;
import com.dimension.square.mapper.ProductMapper;
import com.dimension.square.mapper.StoreMapper;
import com.dimension.square.service.RecommendService;
import com.dimension.square.util.RedisUtil;
import com.dimension.square.vo.ActivityVO;
import com.dimension.square.vo.BannerVO;
import com.dimension.square.vo.HomeRecommendVO;
import com.dimension.square.vo.NewsVO;
import com.dimension.square.vo.ProductVO;
import com.dimension.square.vo.StoreVO;
import com.dimension.square.vo.UserVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 首页推荐服务实现
 * - Banner/News/活动/商品/商家 全部从数据库读取
 * - 登录用户按 Redis 兴趣档案重排活动与商品
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendServiceImpl implements RecommendService {

    private final BannerMapper bannerMapper;
    private final NewsMapper newsMapper;
    private final ActivityMapper activityMapper;
    private final ProductMapper productMapper;
    private final StoreMapper storeMapper;
    private final IpMapper ipMapper;
    private final RedisUtil redisUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String CACHE_INTEREST = "user:interest:";
    /** 首页基础数据缓存 key（重排前，所有用户共用），TTL 5min */
    private static final String CACHE_HOME_BASE = "recommend:home:base";
    private static final long HOME_TTL_MIN = 5;

    @Override
    public HomeRecommendVO home(Long userId) {
        // 1. 读缓存（基础数据，重排前，所有用户共用）
        HomeRecommendVO vo = readHomeCache();
        if (vo == null) {
            // 2. miss → 查 DB 组装基础数据
            vo = loadBaseData();
            // 3. 写缓存
            writeHomeCache(vo);
        }

        // 4. 个性化重排（内存操作，不缓存重排结果）
        Set<String> interestIps = loadInterestIps(userId);
        if (!interestIps.isEmpty() && vo.getHotActivities() != null && vo.getHotProducts() != null) {
            // 复制一份避免污染缓存对象
            List<ActivityVO> activities = new ArrayList<>(vo.getHotActivities());
            List<ProductVO> products = new ArrayList<>(vo.getHotProducts());
            sortByInterest(activities, interestIps, ActivityVO::getIpName, ActivityVO::getHeatScore);
            sortByInterest(products, interestIps, ProductVO::getIpName, ProductVO::getHeatScore);
            vo.setHotActivities(activities);
            vo.setHotProducts(products);
        }

        return vo;
    }

    /** 从 DB 加载首页基础数据（不含个性化重排） */
    private HomeRecommendVO loadBaseData() {
        HomeRecommendVO vo = new HomeRecommendVO();

        // Banner
        List<Banner> banners = bannerMapper.selectList(
                new LambdaQueryWrapper<Banner>()
                        .eq(Banner::getStatus, 1)
                        .orderByAsc(Banner::getSortOrder));
        vo.setBanners(banners.stream().map(this::toBannerVO).collect(Collectors.toList()));

        // News
        List<News> newsList = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, 1)
                        .orderByAsc(News::getSortOrder));
        vo.setNews(newsList.stream().map(this::toNewsVO).collect(Collectors.toList()));

        // 热门活动（按 heatScore 降序取前 6）
        List<Activity> activities = activityMapper.selectList(
                new LambdaQueryWrapper<Activity>()
                        .eq(Activity::getStatus, 1)
                        .orderByDesc(Activity::getHeatScore)
                        .last("LIMIT 6"));
        List<ActivityVO> hotActivities = activities.stream().map(this::activityToVO).collect(Collectors.toList());
        hotActivities.forEach(this::fillActivityStatus);

        // 推荐商品（按 heatScore 降序取前 8）
        List<Product> products = productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getStatus, 1)
                        .orderByDesc(Product::getHeatScore)
                        .last("LIMIT 8"));
        List<ProductVO> hotProducts = products.stream().map(this::productToVO).collect(Collectors.toList());
        hotProducts.forEach(this::fillProductRelations);

        // 推荐商家（is_recommended=1，按 heatScore 降序取前 6）
        List<Store> stores = storeMapper.selectList(
                new LambdaQueryWrapper<Store>()
                        .eq(Store::getStatus, 1)
                        .eq(Store::getIsRecommended, 1)
                        .orderByDesc(Store::getHeatScore)
                        .last("LIMIT 6"));
        List<StoreVO> recommendedStores = stores.stream().map(this::storeToVO).collect(Collectors.toList());

        vo.setHotActivities(hotActivities);
        vo.setHotProducts(hotProducts);
        vo.setRecommendedStores(recommendedStores);
        return vo;
    }

    /** 读首页缓存（用 FastJSON 反序列化，兼容 LocalDateTime） */
    private HomeRecommendVO readHomeCache() {
        try {
            Object val = redisUtil.get(CACHE_HOME_BASE);
            if (val == null) return null;
            if (val instanceof HomeRecommendVO) return (HomeRecommendVO) val;
            String json = com.alibaba.fastjson2.JSON.toJSONString(val);
            return com.alibaba.fastjson2.JSON.parseObject(json, HomeRecommendVO.class);
        } catch (Exception e) {
            log.warn("读取首页缓存失败", e);
            return null;
        }
    }

    /** 写首页缓存 */
    private void writeHomeCache(HomeRecommendVO vo) {
        try {
            redisUtil.set(CACHE_HOME_BASE, vo, HOME_TTL_MIN, java.util.concurrent.TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("写入首页缓存失败", e);
        }
    }

    private BannerVO toBannerVO(Banner b) {
        BannerVO vo = new BannerVO();
        vo.setId(b.getId());
        vo.setTitle(b.getTitle());
        vo.setCover(b.getCover());
        vo.setImage(b.getCover());
        vo.setType(b.getLinkType());
        vo.setTargetId(b.getTargetId());
        vo.setLink(b.getLinkUrl());
        vo.setSortOrder(b.getSortOrder());
        return vo;
    }

    private NewsVO toNewsVO(News n) {
        NewsVO vo = new NewsVO();
        vo.setId(n.getId());
        vo.setTitle(n.getTitle());
        vo.setContent(n.getContent());
        vo.setLinkType(n.getLinkType());
        vo.setTargetId(n.getTargetId());
        vo.setSortOrder(n.getSortOrder());
        vo.setCreateTime(n.getCreateTime());
        return vo;
    }

    private ActivityVO activityToVO(Activity a) {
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
        vo.setTags(parseJsonList(a.getTags()));
        return vo;
    }

    private void fillActivityStatus(ActivityVO vo) {
        LocalDateTime now = LocalDateTime.now();
        if (vo.getEndTime() != null && now.isAfter(vo.getEndTime())) {
            vo.setStatus("ended");
        } else if (vo.getStartTime() != null && now.isBefore(vo.getStartTime())) {
            vo.setStatus("upcoming");
        } else {
            vo.setStatus("ongoing");
        }
    }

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

    private void fillProductRelations(ProductVO vo) {
        if (vo.getIpId() != null) {
            com.dimension.square.entity.Ip ip = ipMapper.selectById(vo.getIpId());
            if (ip != null) vo.setIpName(ip.getName());
        }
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

    /** 读用户兴趣 IP 集合，失败返回空集（不影响主流程） */
    private Set<String> loadInterestIps(Long userId) {
        if (userId == null) return Collections.emptySet();
        try {
            Object cached = redisUtil.get(CACHE_INTEREST + userId);
            if (cached instanceof UserVO.InterestProfile profile) {
                List<String> ips = profile.getIpTags();
                if (ips != null && !ips.isEmpty()) return new HashSet<>(ips);
            }
        } catch (Exception e) {
            log.warn("读取用户兴趣档案失败, userId={}", userId, e);
        }
        return Collections.emptySet();
    }

    private <T> void sortByInterest(List<T> list, Set<String> ips,
                                     Function<T, String> ipNameGetter,
                                     Function<T, Integer> heatScoreGetter) {
        list.sort((a, b) -> {
            String aIp = ipNameGetter.apply(a);
            String bIp = ipNameGetter.apply(b);
            boolean aHit = aIp != null && ips.contains(aIp);
            boolean bHit = bIp != null && ips.contains(bIp);
            if (aHit != bHit) return aHit ? -1 : 1;
            return Integer.compare(
                    heatScoreGetter.apply(b) == null ? 0 : heatScoreGetter.apply(b),
                    heatScoreGetter.apply(a) == null ? 0 : heatScoreGetter.apply(a));
        });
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
}
