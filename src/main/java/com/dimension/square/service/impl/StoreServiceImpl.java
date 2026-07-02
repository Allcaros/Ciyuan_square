package com.dimension.square.service.impl;

import com.dimension.square.common.PageResult;
import com.dimension.square.service.StoreService;
import com.dimension.square.util.MockJsonUtil;
import com.dimension.square.vo.StoreVO;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 店铺 Service 实现
 *
 * 备注：当前为 Mock 阶段实现，从 mock/stores.json 读取数据并按参数过滤。
 * 真实接入数据库后，此处替换为对应的 Mapper 调用。
 */
@Slf4j
@Service
public class StoreServiceImpl implements StoreService {

    @Override
    public PageResult<StoreVO> list(String keyword, String ipTag, String floor,
                                     String sort, String entry, Integer page, Integer size) {
        log.info("商家列表查询: keyword={}, ipTag={}, floor={}, sort={}, entry={}, page={}, size={}",
                keyword, ipTag, floor, sort, entry, page, size);

        List<StoreVO> all = MockJsonUtil.readList("stores.json", StoreVO.class);

        // ===== 过滤 =====
        List<StoreVO> filtered = all.stream()
                .filter(s -> matchesKeyword(s, keyword))
                .filter(s -> matchesIpTag(s, ipTag))
                .filter(s -> matchesFloor(s, floor))
                .filter(s -> matchesEntry(s, entry))
                .collect(Collectors.toList());

        // ===== 排序 =====
        sortList(filtered, sort);

        // ===== 分页 =====
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : size;
        int total = filtered.size();
        int from = Math.min((p - 1) * s, total);
        int to = Math.min(from + s, total);
        List<StoreVO> pageList = filtered.subList(from, to);

        return PageResult.of(pageList, total, (long) p, (long) s);
    }

    @Override
    public StoreVO detail(Long id) {
        log.info("商家详情查询: id={}", id);
        if (id != null && id == 1L) {
            return MockJsonUtil.readData("store_detail_1.json", StoreVO.class);
        }
        List<StoreVO> list = MockJsonUtil.readList("stores.json", StoreVO.class);
        return list.stream()
                .filter(s -> s.getId() != null && s.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    // ============ 私有方法 ============

    private boolean matchesKeyword(StoreVO s, String keyword) {
        if (!StringUtils.hasText(keyword)) return true;
        String kw = keyword.trim().toLowerCase(Locale.ROOT);
        return contains(s.getName(), kw)
                || contains(s.getDescription(), kw)
                || (s.getIpTags() != null && s.getIpTags().stream().anyMatch(t -> contains(t, kw)));
    }

    private boolean matchesIpTag(StoreVO s, String ipTag) {
        if (!StringUtils.hasText(ipTag) || "全部".equals(ipTag)) return true;
        return s.getIpTags() != null
                && s.getIpTags().stream().anyMatch(t -> t != null && t.equalsIgnoreCase(ipTag));
    }

    private boolean matchesFloor(StoreVO s, String floor) {
        if (!StringUtils.hasText(floor) || "全部".equals(floor)) return true;
        return floor.equalsIgnoreCase(s.getFloor());
    }

    private boolean matchesEntry(StoreVO s, String entry) {
        if (!StringUtils.hasText(entry) || "全部".equals(entry)) return true;
        return switch (entry) {
            case "recommended" -> Boolean.TRUE.equals(s.getIsRecommended());
            case "new" -> Boolean.TRUE.equals(s.getIsNew());
            default -> true;
        };
    }

    private void sortList(List<StoreVO> list, String sort) {
        if (!StringUtils.hasText(sort) || "default".equalsIgnoreCase(sort) || "heat".equalsIgnoreCase(sort)) {
            list.sort(Comparator.comparing(StoreVO::getHeatScore,
                    Comparator.nullsLast(Comparator.reverseOrder())));
            return;
        }
        switch (sort.toLowerCase(Locale.ROOT)) {
            case "rating" -> list.sort(Comparator.comparing(StoreVO::getRating,
                    Comparator.nullsLast(Comparator.reverseOrder())));
            case "sales" -> list.sort(Comparator.comparing(StoreVO::getSales,
                    Comparator.nullsLast(Comparator.reverseOrder())));
            case "distance" -> list.sort(Comparator.comparing(StoreVO::getDistance,
                    Comparator.nullsLast(Comparator.naturalOrder())));
            case "latest" -> list.sort(Comparator.comparing(StoreVO::getCreateTime,
                    Comparator.nullsLast(Comparator.reverseOrder())));
            default -> log.warn("未识别的排序方式: {}", sort);
        }
    }

    private boolean contains(String src, String kw) {
        return src != null && src.toLowerCase(Locale.ROOT).contains(kw);
    }
}
