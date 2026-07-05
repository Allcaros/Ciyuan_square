package com.dimension.square.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dimension.square.common.PageResult;
import com.dimension.square.entity.Ip;
import com.dimension.square.entity.Product;
import com.dimension.square.entity.Store;
import com.dimension.square.entity.UserFavorite;
import com.dimension.square.mapper.IpMapper;
import com.dimension.square.mapper.ProductMapper;
import com.dimension.square.mapper.StoreMapper;
import com.dimension.square.mapper.UserFavoriteMapper;
import com.dimension.square.service.ProductService;
import com.dimension.square.util.RedisUtil;
import com.dimension.square.vo.ProductVO;
import com.dimension.square.vo.RelatedItemVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 商品服务实现 - 真实 DB 查询 + Redis 缓存
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductMapper productMapper;
    private final IpMapper ipMapper;
    private final StoreMapper storeMapper;
    private final UserFavoriteMapper userFavoriteMapper;
    private final RedisUtil redisUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // 缓存 key 前缀与 TTL
    private static final String CACHE_LIST_PREFIX = "product:list:";
    private static final String CACHE_DETAIL_PREFIX = "product:detail:";
    private static final long LIST_TTL_MIN = 5;
    private static final long DETAIL_TTL_MIN = 30;

    /** 限定商品库存阈值（stock <= 此值视为限定） */
    private static final int LIMITED_STOCK_THRESHOLD = 50;

    @Override
    public PageResult<ProductVO> list(String keyword, String category, String ipName, String type,
                                       String stockStatus, Boolean isLimited, Long storeId,
                                       BigDecimal minPrice, BigDecimal maxPrice,
                                       String sort, Integer page, Integer size) {
        log.info("商品列表查询: keyword={}, ipName={}, type={}, storeId={}, sort={}, minPrice={}, maxPrice={}",
                keyword, ipName, type, storeId, sort, minPrice, maxPrice);

        // 缓存读取
        String cacheKey = buildListCacheKey(keyword, category, ipName, type, stockStatus, isLimited,
                storeId, minPrice, maxPrice, sort, page, size);
        PageResult<ProductVO> cached = readCache(cacheKey, PageResult.class);
        if (cached != null) {
            return cached;
        }

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, 1);

        // 关键词
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Product::getName, kw)
                    .or().like(Product::getDescription, kw));
        }
        // 商家筛选
        if (storeId != null) {
            wrapper.eq(Product::getStoreId, storeId);
        }
        // 限定筛选：stock <= 阈值
        if (Boolean.TRUE.equals(isLimited)) {
            wrapper.le(Product::getStock, LIMITED_STOCK_THRESHOLD);
        }
        // 价格区间
        if (minPrice != null) {
            wrapper.ge(Product::getPrice, minPrice);
        }
        if (maxPrice != null) {
            wrapper.le(Product::getPrice, maxPrice);
        }

        // IP 筛选：先查 ip 表拿 ipId
        if (ipName != null && !ipName.trim().isEmpty()) {
            Ip ip = ipMapper.selectOne(new LambdaQueryWrapper<Ip>().eq(Ip::getName, ipName).last("LIMIT 1"));
            if (ip != null) {
                wrapper.eq(Product::getIpId, ip.getId());
            } else {
                return PageResult.of(List.of(), 0L, page == null ? 1L : page.longValue(), size == null ? 10L : size.longValue());
            }
        }

        // 排序：heat(默认) / sales / price_asc / price_desc / latest
        if ("price_asc".equals(sort)) {
            wrapper.orderByAsc(Product::getPrice);
        } else if ("price_desc".equals(sort)) {
            wrapper.orderByDesc(Product::getPrice);
        } else if ("sales".equals(sort)) {
            wrapper.orderByDesc(Product::getSaleCount);
        } else if ("latest".equals(sort)) {
            wrapper.orderByDesc(Product::getCreateTime);
        } else {
            wrapper.orderByDesc(Product::getHeatScore);
        }

        List<Product> products = productMapper.selectList(wrapper);
        List<ProductVO> all = products.stream().map(this::toVO).collect(Collectors.toList());
        all.forEach(this::fillRelations);
        all.forEach(this::fillStockStatus);

        // type 筛选（DB 无 type 字段，按 toVO 推断值内存过滤）
        if (type != null && !type.isEmpty()) {
            all = all.stream().filter(vo -> type.equals(vo.getType())).collect(Collectors.toList());
        }
        // stockStatus 筛选（根据 stock 计算）
        if (stockStatus != null && !stockStatus.isEmpty()) {
            all = all.stream().filter(vo -> stockStatus.equals(vo.getStockStatus())).collect(Collectors.toList());
        }

        // 手动分页
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : size;
        int total = all.size();
        int fromIndex = (p - 1) * s;
        int toIndex = Math.min(fromIndex + s, total);
        List<ProductVO> pageList = fromIndex < total ? all.subList(fromIndex, toIndex) : List.of();

        PageResult<ProductVO> result = PageResult.of(pageList, total, (long) p, (long) s);
        writeCache(cacheKey, result, LIST_TTL_MIN);
        return result;
    }

    @Override
    public ProductVO detail(Long id, Long userId) {
        log.info("商品详情查询: id={}, userId={}", id, userId);
        // 缓存读取
        String cacheKey = CACHE_DETAIL_PREFIX + id;
        ProductVO cached = readCache(cacheKey, ProductVO.class);
        if (cached != null) {
            return cached;
        }
        Product product = productMapper.selectById(id);
        if (product == null) return null;
        // 下架商品不返回详情（防止缓存中残留的推荐指向已下架商品）
        if (product.getStatus() == null || product.getStatus() != 1) {
            log.info("商品{}已下架，不返回详情", id);
            return null;
        }

        ProductVO vo = toVO(product);
        fillRelations(vo);
        fillStockStatus(vo);
        // 同类型推荐（本店，排除当前，按热度）
        fillSameTypeRecommend(vo);
        // 同 IP 推荐（本店，排除当前，按热度）
        fillSameIpRecommend(vo);
        // 相关推荐（同 IP 跨店，排除当前+本店，按热度）
        fillRelatedItems(vo);
        writeCache(cacheKey, vo, DETAIL_TTL_MIN);
        return vo;
    }

    @Override
    public void favorite(Long id, Long userId) {
        log.info("用户{}收藏商品{}", userId, id);
        UserFavorite exist = userFavoriteMapper.selectOne(
                new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .eq(UserFavorite::getTargetId, id)
                        .eq(UserFavorite::getTargetType, "product"));
        if (exist != null) {
            userFavoriteMapper.deleteById(exist.getId());
        } else {
            UserFavorite fav = new UserFavorite();
            fav.setUserId(userId);
            fav.setTargetId(id);
            fav.setTargetType("product");
            fav.setCreateTime(java.time.LocalDateTime.now());
            userFavoriteMapper.insert(fav);
        }
        // 收藏操作不影响商品内容，无需失效缓存
    }

    // ============ 私有方法 ============

    private ProductVO toVO(Product p) {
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
        // isLimited：库存 <= 阈值视为限定
        vo.setIsLimited(p.getStock() != null && p.getStock() <= LIMITED_STOCK_THRESHOLD);
        // saleMethod：限定商品标记为 limited，其余 normal
        vo.setSaleMethod(Boolean.TRUE.equals(vo.getIsLimited()) ? "limited" : "normal");
        // type：DB 无 type 字段，按商品名称关键词推断
        vo.setType(inferType(p.getName()));
        return vo;
    }

    /** 填充 ipName、storeName、tag */
    private void fillRelations(ProductVO vo) {
        if (vo.getIpId() != null) {
            Ip ip = ipMapper.selectById(vo.getIpId());
            if (ip != null) vo.setIpName(ip.getName());
        }
        if (vo.getStoreId() != null) {
            Store store = storeMapper.selectById(vo.getStoreId());
            if (store != null) vo.setStoreName(store.getName());
        }
        // tag：根据 heatScore 判断
        if (vo.getHeatScore() != null && vo.getHeatScore() >= 90) {
            vo.setTag("热销");
        } else if (vo.getCreateTime() != null
                && vo.getCreateTime().isAfter(java.time.LocalDateTime.now().minusDays(7))) {
            vo.setTag("新品");
        }
    }

    /** 填充库存状态 */
    private void fillStockStatus(ProductVO vo) {
        if (vo.getStock() == null || vo.getStock() <= 0) {
            vo.setStockStatus("out_of_stock");
        } else if (vo.getStock() <= 10) {
            vo.setStockStatus("low_stock");
        } else {
            vo.setStockStatus("in_stock");
        }
    }

    /**
     * 根据商品名称推断类型（DB 无 type 字段）
     * 优先级：手办 > 立牌 > 徽章 > 毛绒 > 盲盒 > cos > 包
     */
    private String inferType(String name) {
        if (name == null || name.isBlank()) return null;
        // figure：手办 / 可动人偶 / 道具 / 摆件 / 立体书
        if (name.contains("手办") || name.contains("可动人偶") || name.contains("道具")
                || name.contains("摆件") || name.contains("立体书")) {
            return "figure";
        }
        // standee：立牌
        if (name.contains("立牌")) return "standee";
        // badge：徽章 / 拍立得 / 海报 / 卡牌 / 卡组
        if (name.contains("徽章") || name.contains("拍立得") || name.contains("海报")
                || name.contains("卡牌") || name.contains("卡组")) {
            return "badge";
        }
        // plush：毛绒 / 玩偶 / 抱枕
        if (name.contains("毛绒") || name.contains("玩偶") || name.contains("抱枕")) {
            return "plush";
        }
        // blindbox：盲盒
        if (name.contains("盲盒")) return "blindbox";
        // cosplay：cos / 演出服
        if (name.contains("cos") || name.toLowerCase().contains("cosplay") || name.contains("演出服")) {
            return "cosplay";
        }
        // bag：痛包（排除"卡包"）
        if (name.contains("包") && !name.contains("卡包")) return "bag";
        return null;
    }

    /** 同类型推荐（本店同 type，排除当前，按热度取 4 条） */
    private void fillSameTypeRecommend(ProductVO vo) {
        if (vo.getStoreId() == null) {
            vo.setSameTypeProducts(new ArrayList<>());
            return;
        }
        List<Product> sameStore = productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getStoreId, vo.getStoreId())
                        .eq(Product::getStatus, 1)
                        .ne(Product::getId, vo.getId())
                        .orderByDesc(Product::getHeatScore)
                        .last("LIMIT 20"));
        // 按当前商品 type 过滤（type 为推断值）
        String currentType = vo.getType();
        if (currentType != null) {
            sameStore = sameStore.stream()
                    .filter(p -> currentType.equals(inferType(p.getName())))
                    .collect(Collectors.toList());
        }
        if (sameStore.size() > 4) sameStore = sameStore.subList(0, 4);
        vo.setSameTypeProducts(toRelatedItems(sameStore));
    }

    /** 同 IP 推荐（本店同 IP，排除当前，按热度取 4 条） */
    private void fillSameIpRecommend(ProductVO vo) {
        if (vo.getIpId() == null || vo.getStoreId() == null) {
            vo.setSameIpProducts(new ArrayList<>());
            return;
        }
        List<Product> sameIp = productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getIpId, vo.getIpId())
                        .eq(Product::getStoreId, vo.getStoreId())
                        .eq(Product::getStatus, 1)
                        .ne(Product::getId, vo.getId())
                        .orderByDesc(Product::getHeatScore)
                        .last("LIMIT 4"));
        vo.setSameIpProducts(toRelatedItems(sameIp));
    }

    /** 相关推荐（同 IP 跨店，排除当前+本店，按热度取 4 条） */
    private void fillRelatedItems(ProductVO vo) {
        if (vo.getIpId() == null) {
            vo.setRelatedItems(new ArrayList<>());
            return;
        }
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .eq(Product::getIpId, vo.getIpId())
                .eq(Product::getStatus, 1)
                .ne(Product::getId, vo.getId())
                .orderByDesc(Product::getHeatScore)
                .last("LIMIT 4");
        if (vo.getStoreId() != null) {
            wrapper.ne(Product::getStoreId, vo.getStoreId());
        }
        List<Product> related = productMapper.selectList(wrapper);
        vo.setRelatedItems(toRelatedItems(related));
    }

    /** Product 列表 → RelatedItemVO 列表 */
    private List<RelatedItemVO> toRelatedItems(List<Product> products) {
        if (products == null || products.isEmpty()) return new ArrayList<>();
        return products.stream().map(p -> {
            RelatedItemVO item = new RelatedItemVO();
            item.setId(p.getId());
            item.setTitle(p.getName());
            item.setCover(p.getCover());
            item.setPrice(p.getPrice());
            item.setType("product");
            return item;
        }).collect(Collectors.toList());
    }

    // ============ 缓存辅助 ============

    /**
     * 构建列表缓存 key（仅拼非空参数，精简命名）
     * 示例：product:list:p1（第1页默认查询）
     *       product:list:ip:原神:p1（按原神 IP 筛选第1页）
     *       product:list:type:figure:sort:latest:p1（手办类型+最新排序第1页）
     */
    private String buildListCacheKey(String keyword, String category, String ipName, String type,
                                      String stockStatus, Boolean isLimited, Long storeId,
                                      BigDecimal minPrice, BigDecimal maxPrice, String sort,
                                      Integer page, Integer size) {
        StringBuilder sb = new StringBuilder(CACHE_LIST_PREFIX);
        if (keyword != null && !keyword.trim().isEmpty()) sb.append("kw:").append(keyword.trim()).append(":");
        if (category != null && !category.isEmpty()) sb.append("cat:").append(category).append(":");
        if (ipName != null && !ipName.trim().isEmpty()) sb.append("ip:").append(ipName).append(":");
        if (type != null && !type.isEmpty()) sb.append("type:").append(type).append(":");
        if (stockStatus != null && !stockStatus.isEmpty()) sb.append("stock:").append(stockStatus).append(":");
        if (Boolean.TRUE.equals(isLimited)) sb.append("limited:").append(":");
        if (storeId != null) sb.append("store:").append(storeId).append(":");
        if (minPrice != null) sb.append("min:").append(minPrice).append(":");
        if (maxPrice != null) sb.append("max:").append(maxPrice).append(":");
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

    private void writeCache(String key, Object value, long ttlMinutes) {
        try {
            redisUtil.set(key, value, ttlMinutes, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("缓存写入失败, key={}", key, e);
        }
    }

    /** 失效所有商品列表缓存（库存变更等场景） */
    private void evictListCaches() {
        try {
            java.util.Set<String> keys = redisUtil.keys(CACHE_LIST_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redisUtil.delete(keys);
            }
        } catch (Exception e) {
            log.warn("失效商品列表缓存失败", e);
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
}
