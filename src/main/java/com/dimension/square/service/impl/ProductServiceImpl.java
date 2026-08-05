package com.dimension.square.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dimension.square.common.BizException;
import com.dimension.square.common.PageResult;
import com.dimension.square.common.ResultCode;
import com.dimension.square.entity.Ip;
import com.dimension.square.entity.Product;
import com.dimension.square.entity.Store;
import com.dimension.square.mapper.IpMapper;
import com.dimension.square.mapper.ProductMapper;
import com.dimension.square.mapper.StoreMapper;
import com.dimension.square.service.ProductService;
import com.dimension.square.util.RedisUtil;
import com.dimension.square.vo.ProductVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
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
    private final StoreMapper storeMapper;
    private final IpMapper ipMapper;
    private final RedisUtil redisUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // ============ 缓存常量 ============
    private static final String CACHE_LIST_PREFIX = "product:list:";
    private static final String CACHE_DETAIL_PREFIX = "product:detail:";
    private static final long LIST_TTL_MIN = 5;
    private static final long DETAIL_TTL_MIN = 30;

    @Override
    public PageResult<ProductVO> list(String keyword, String category, String ipNames, String types,
                                       String stockStatus, Boolean isLimited, Long storeId, String sort,
                                       Integer page, Integer size) {
        log.info("商品列表查询: keyword={}, ipNames={}, types={}, storeId={}, sort={}",
                keyword, ipNames, types, storeId, sort);

        // 1. 读缓存
        String cacheKey = buildListCacheKey(keyword, category, ipNames, types, stockStatus,
                isLimited, storeId, sort, page, size);
        PageResult<ProductVO> cached = readCache(cacheKey, PageResult.class);
        if (cached != null) return cached;

        // 2. 构建 DB 查询
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, 1);

        // 关键词
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Product::getName, kw)
                    .or().like(Product::getDescription, kw));
        }
        // 类型筛选（B3/I15：DB 无 type 列，按商品名 LIKE 匹配中文关键词；多选用 OR 连接）
        if (types != null && !types.trim().isEmpty()) {
            List<String> cnKeywords = Arrays.stream(types.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty() && !"全部".equals(s))
                    .map(this::typeToCnKeyword)
                    .filter(java.util.Objects::nonNull)
                    .collect(Collectors.toList());
            if (!cnKeywords.isEmpty()) {
                wrapper.and(w -> {
                    for (int i = 0; i < cnKeywords.size(); i++) {
                        if (i == 0) w.like(Product::getName, cnKeywords.get(i));
                        else w.or().like(Product::getName, cnKeywords.get(i));
                    }
                });
            }
        }
        // IP 筛选（多选或关系）：先批量查 ipId，再用 IN 过滤
        if (ipNames != null && !ipNames.trim().isEmpty()) {
            List<String> nameList = Arrays.stream(ipNames.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty() && !"全部".equals(s))
                    .collect(Collectors.toList());
            if (!nameList.isEmpty()) {
                List<Ip> ips = ipMapper.selectList(new LambdaQueryWrapper<Ip>().in(Ip::getName, nameList));
                if (ips.isEmpty()) {
                    // IP 全部不存在，返回空
                    return PageResult.of(List.of(), 0L,
                            page == null ? 1L : page.longValue(),
                            size == null ? 10L : size.longValue());
                }
                List<Long> ipIds = ips.stream().map(Ip::getId).collect(Collectors.toList());
                wrapper.in(Product::getIpId, ipIds);
            }
        }
        // 库存状态筛选
        if (stockStatus != null && !stockStatus.isEmpty() && !"全部".equals(stockStatus)) {
            switch (stockStatus) {
                case "in_stock" -> wrapper.ge(Product::getStock, 10);
                case "low_stock" -> wrapper.gt(Product::getStock, 0).lt(Product::getStock, 10);
                case "out_of_stock" -> wrapper.eq(Product::getStock, 0);
                case "preorder" -> wrapper.eq(Product::getStock, 0); // 暂用 0 库存近似
                default -> {}
            }
        }
        // 限定商品筛选（DB 无 is_limited 字段，用 tag like '限定' 近似）
        if (Boolean.TRUE.equals(isLimited)) {
            wrapper.like(Product::getName, "限定");
        }
        // 商家筛选
        if (storeId != null) {
            wrapper.eq(Product::getStoreId, storeId);
        }

        // 排序
        if (sort == null || sort.isEmpty() || "default".equalsIgnoreCase(sort)) {
            wrapper.orderByDesc(Product::getHeatScore);
        } else if ("sales".equalsIgnoreCase(sort)) {
            wrapper.orderByDesc(Product::getSaleCount);
        } else if ("price_asc".equalsIgnoreCase(sort)) {
            wrapper.orderByAsc(Product::getPrice);
        } else if ("price_desc".equalsIgnoreCase(sort)) {
            wrapper.orderByDesc(Product::getPrice);
        } else if ("latest".equalsIgnoreCase(sort)) {
            wrapper.orderByDesc(Product::getCreateTime);
        }

        // 3. DB 分页
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : size;
        Page<Product> dbPage = new Page<>(p, s);
        Page<Product> resultPage = productMapper.selectPage(dbPage, wrapper);
        List<Product> products = resultPage.getRecords();
        long total = resultPage.getTotal();

        // 4. 转 VO + 批量填充 storeName/ipName
        List<ProductVO> voList = products.stream().map(this::toVO).collect(Collectors.toList());
        fillRelatedNames(voList);

        PageResult<ProductVO> pageResult = PageResult.of(voList, total, (long) p, (long) s);

        // 5. 写缓存
        writeCache(cacheKey, pageResult, LIST_TTL_MIN);

        return pageResult;
    }

    @Override
    public ProductVO detail(Long id, Long userId) {
        log.info("商品详情查询: id={}, userId={}", id, userId);

        // 1. 读缓存
        String cacheKey = CACHE_DETAIL_PREFIX + id;
        ProductVO cached = readCache(cacheKey, ProductVO.class);
        if (cached != null) return cached;

        // 2. 查 DB
        Product product = productMapper.selectById(id);
        if (product == null) {
            // 修复 I12：资源不存在抛 404 而非返回 null
            throw new BizException(ResultCode.NOT_FOUND);
        }
        if (product.getStatus() == null || product.getStatus() != 1) {
            log.info("商品{}已下架", id);
            throw new BizException(ResultCode.RESOURCE_OFFLINE, "商品已下架");
        }

        ProductVO vo = toVO(product);
        fillStoreName(vo);
        fillIpName(vo);
        fillRecommendations(vo);

        // 3. 写缓存
        writeCache(cacheKey, vo, DETAIL_TTL_MIN);

        return vo;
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
        // 派生字段
        vo.setIsLimited(p.getName() != null && p.getName().contains("限定"));
        vo.setTag(deriveTag(p));
        vo.setStockStatus(deriveStockStatus(p));
        return vo;
    }

    /**
     * 修复 B3/I15：前端 type 枚举 → 商品名中文关键词映射
     * DB 无 type 列，用名称 LIKE 近似匹配（ponytail：不建表不扩字段）
     */
    private String typeToCnKeyword(String type) {
        if (type == null) return null;
        return switch (type) {
            case "figure" -> "手办";
            case "badge" -> "徽章";
            case "standee" -> "立牌";
            case "plush" -> "毛绒";
            case "bag" -> "痛包";
            case "cosplay" -> "cos";
            case "blindbox" -> "盲盒";
            default -> null;
        };
    }

    private String deriveTag(Product p) {
        LocalDateTime threshold = LocalDateTime.now().minusDays(30);
        if (p.getCreateTime() != null && p.getCreateTime().isAfter(threshold)) {
            return "新品";
        }
        if (p.getSaleCount() != null && p.getSaleCount() > 50) {
            return "热销";
        }
        return null;
    }

    private String deriveStockStatus(Product p) {
        if (p.getStock() == null || p.getStock() == 0) return "out_of_stock";
        if (p.getStock() < 10) return "low_stock";
        return "in_stock";
    }

    /** 批量填充 storeName 和 ipName */
    private void fillRelatedNames(List<ProductVO> voList) {
        if (voList == null || voList.isEmpty()) return;

        // 批量查 storeName
        List<Long> storeIds = voList.stream()
                .map(ProductVO::getStoreId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (!storeIds.isEmpty()) {
            List<Store> stores = storeMapper.selectBatchIds(storeIds);
            Map<Long, String> storeNameMap = stores.stream()
                    .collect(Collectors.toMap(Store::getId, Store::getName));
            voList.forEach(vo -> vo.setStoreName(storeNameMap.get(vo.getStoreId())));
        }

        // 批量查 ipName
        List<Long> ipIds = voList.stream()
                .map(ProductVO::getIpId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (!ipIds.isEmpty()) {
            List<Ip> ips = ipMapper.selectBatchIds(ipIds);
            Map<Long, String> ipNameMap = ips.stream()
                    .collect(Collectors.toMap(Ip::getId, Ip::getName));
            voList.forEach(vo -> vo.setIpName(ipNameMap.get(vo.getIpId())));
        }
    }

    private void fillStoreName(ProductVO vo) {
        if (vo.getStoreId() == null) return;
        Store store = storeMapper.selectById(vo.getStoreId());
        if (store != null) {
            vo.setStoreName(store.getName());
        }
    }

    private void fillIpName(ProductVO vo) {
        if (vo.getIpId() == null) return;
        Ip ip = ipMapper.selectById(vo.getIpId());
        if (ip != null) {
            vo.setIpName(ip.getName());
        }
    }

    /** 填充相关推荐：同类型 + 同 IP（各取 4 个，排除自己） */
    private void fillRecommendations(ProductVO vo) {
        if (vo.getId() == null) return;

        // 同类型推荐（按 heatScore 降序取 4）
        if (vo.getStoreId() != null) {
            List<Product> sameStore = productMapper.selectList(
                    new LambdaQueryWrapper<Product>()
                            .eq(Product::getStoreId, vo.getStoreId())
                            .eq(Product::getStatus, 1)
                            .ne(Product::getId, vo.getId())
                            .orderByDesc(Product::getHeatScore)
                            .last("LIMIT 4"));
            vo.setRelatedItems(sameStore.stream().map(this::toRelatedItem).collect(Collectors.toList()));
        }
    }

    private com.dimension.square.vo.RelatedItemVO toRelatedItem(Product p) {
        com.dimension.square.vo.RelatedItemVO item = new com.dimension.square.vo.RelatedItemVO();
        item.setId(p.getId());
        item.setTitle(p.getName());
        item.setCover(p.getCover());
        item.setPrice(p.getPrice());
        item.setType("product");
        return item;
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

    private String buildListCacheKey(String keyword, String category, String ipNames, String types,
                                      String stockStatus, Boolean isLimited, Long storeId, String sort,
                                      Integer page, Integer size) {
        StringBuilder sb = new StringBuilder(CACHE_LIST_PREFIX);
        if (keyword != null && !keyword.trim().isEmpty()) sb.append("kw:").append(keyword.trim()).append(":");
        if (category != null && !category.isEmpty()) sb.append("cat:").append(category).append(":");
        if (ipNames != null && !ipNames.trim().isEmpty()) sb.append("ip:").append(ipNames.trim()).append(":");
        if (types != null && !types.trim().isEmpty()) sb.append("type:").append(types.trim()).append(":");
        if (stockStatus != null && !stockStatus.isEmpty() && !"全部".equals(stockStatus)) sb.append("stock:").append(stockStatus).append(":");
        if (isLimited != null && isLimited) sb.append("limited:");
        if (storeId != null) sb.append("store:").append(storeId).append(":");
        if (sort != null && !sort.isEmpty() && !"default".equalsIgnoreCase(sort)) sb.append("sort:").append(sort).append(":");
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
}
