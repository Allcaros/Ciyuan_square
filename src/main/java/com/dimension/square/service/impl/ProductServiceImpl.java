package com.dimension.square.service.impl;

import com.dimension.square.common.PageResult;
import com.dimension.square.service.ProductService;
import com.dimension.square.util.MockJsonUtil;
import com.dimension.square.vo.ProductVO;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 商品 Service 实现
 *
 * 备注：当前为 Mock 阶段实现，从 mock/products.json 读取数据并按参数过滤。
 * 真实接入数据库后，此处替换为对应的 Mapper 调用。
 */
@Slf4j
@Service
public class ProductServiceImpl implements ProductService {

    @Override
    public PageResult<ProductVO> list(String keyword, String category, String ipName, String type,
                                       String stockStatus, Boolean isLimited, Long storeId, String sort,
                                       Integer page, Integer size) {
        log.info("商品列表查询: keyword={}, category={}, ipName={}, type={}, stockStatus={}, "
                        + "isLimited={}, storeId={}, sort={}, page={}, size={}",
                keyword, category, ipName, type, stockStatus, isLimited, storeId, sort, page, size);

        List<ProductVO> all = MockJsonUtil.readList("products.json", ProductVO.class);

        // ===== 过滤 =====
        List<ProductVO> filtered = all.stream()
                .filter(p -> matchesKeyword(p, keyword))
                .filter(p -> matchesCategory(p, category))
                .filter(p -> matchesIpName(p, ipName))
                .filter(p -> matchesType(p, type))
                .filter(p -> matchesStockStatus(p, stockStatus))
                .filter(p -> matchesLimited(p, isLimited))
                .filter(p -> matchesStoreId(p, storeId))
                .collect(Collectors.toList());

        // ===== 排序 =====
        sortList(filtered, sort);

        // ===== 分页 =====
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : size;
        int total = filtered.size();
        int from = Math.min((p - 1) * s, total);
        int to = Math.min(from + s, total);
        List<ProductVO> pageList = filtered.subList(from, to);

        return PageResult.of(pageList, total, (long) p, (long) s);
    }

    @Override
    public ProductVO detail(Long id, Long userId) {
        log.info("商品详情查询: id={}, userId={}", id, userId);
        if (id != null && id == 1L) {
            return MockJsonUtil.readData("product_detail_1.json", ProductVO.class);
        }
        List<ProductVO> list = MockJsonUtil.readList("products.json", ProductVO.class);
        return list.stream()
                .filter(p -> p.getId() != null && p.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    @Override
    public void favorite(Long id, Long userId) {
        log.info("商品收藏: id={}, userId={}", id, userId);
        // Mock 阶段：收藏成功，无持久化
    }

    // ============ 私有方法 ============

    private boolean matchesKeyword(ProductVO p, String keyword) {
        if (!StringUtils.hasText(keyword)) return true;
        String kw = keyword.trim().toLowerCase(Locale.ROOT);
        return contains(p.getName(), kw) || contains(p.getIpName(), kw);
    }

    private boolean matchesCategory(ProductVO p, String category) {
        if (!StringUtils.hasText(category) || "all".equalsIgnoreCase(category)
                || "推荐".equals(category) || "关注".equals(category)) {
            return true;
        }
        // 分类 Tab 模糊匹配 type/ipName
        String c = category.trim();
        return equalsIgnoreCase(p.getType(), c) || contains(p.getIpName(), c);
    }

    private boolean matchesIpName(ProductVO p, String ipName) {
        if (!StringUtils.hasText(ipName) || "全部".equals(ipName)) return true;
        return equalsIgnoreCase(p.getIpName(), ipName);
    }

    private boolean matchesType(ProductVO p, String type) {
        if (!StringUtils.hasText(type) || "全部".equals(type)) return true;
        return equalsIgnoreCase(p.getType(), type);
    }

    private boolean matchesStockStatus(ProductVO p, String stockStatus) {
        if (!StringUtils.hasText(stockStatus) || "全部".equals(stockStatus)) return true;
        return equalsIgnoreCase(p.getStockStatus(), stockStatus);
    }

    private boolean matchesLimited(ProductVO p, Boolean isLimited) {
        if (isLimited == null) return true;
        return Boolean.TRUE.equals(p.getIsLimited()) == isLimited;
    }

    private boolean matchesStoreId(ProductVO p, Long storeId) {
        if (storeId == null) return true;
        return storeId.equals(p.getStoreId());
    }

    private void sortList(List<ProductVO> list, String sort) {
        if (!StringUtils.hasText(sort) || "default".equalsIgnoreCase(sort)) {
            // 默认：热度降序
            list.sort(Comparator.comparing(ProductVO::getHeatScore,
                    Comparator.nullsLast(Comparator.reverseOrder())));
            return;
        }
        switch (sort.toLowerCase(Locale.ROOT)) {
            case "sales" -> list.sort(Comparator.comparing(ProductVO::getSales,
                    Comparator.nullsLast(Comparator.reverseOrder())));
            case "price_asc" -> list.sort(Comparator.comparing(ProductVO::getPrice,
                    Comparator.nullsLast(Comparator.naturalOrder())));
            case "price_desc" -> list.sort(Comparator.comparing(ProductVO::getPrice,
                    Comparator.nullsLast(Comparator.reverseOrder())));
            case "latest" -> list.sort(Comparator.comparing(ProductVO::getCreateTime,
                    Comparator.nullsLast(Comparator.reverseOrder())));
            default -> log.warn("未识别的排序方式: {}", sort);
        }
    }

    private boolean contains(String src, String kw) {
        return src != null && src.toLowerCase(Locale.ROOT).contains(kw);
    }

    private boolean equalsIgnoreCase(String a, String b) {
        return a != null && a.equalsIgnoreCase(b);
    }

    // 防止 BigDecimal 警告
    @SuppressWarnings("unused")
    private static final BigDecimal ZERO = BigDecimal.ZERO;
}
