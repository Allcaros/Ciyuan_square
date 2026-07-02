package com.dimension.square.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dimension.square.common.PageResult;
import com.dimension.square.dto.SignupReq;
import com.dimension.square.entity.UserActivitySignup;
import com.dimension.square.mapper.UserActivitySignupMapper;
import com.dimension.square.service.ActivityService;
import com.dimension.square.util.MockJsonUtil;
import com.dimension.square.vo.ActivityVO;
import com.dimension.square.vo.ProductVO;
import com.dimension.square.vo.StoreVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 活动服务实现
 * 当前为 Mock 数据阶段，后续替换为数据库查询
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityServiceImpl implements ActivityService {

    private final UserActivitySignupMapper userActivitySignupMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public PageResult<ActivityVO> list(String type, String keyword, String date, Long storeId,
                                        Integer page, Integer size) {
        log.info("活动列表查询: type={}, keyword={}, date={}, storeId={}, page={}, size={}",
                type, keyword, date, storeId, page, size);
        List<ActivityVO> all = MockJsonUtil.readList("activities.json", ActivityVO.class);

        // 计算活动状态
        all.forEach(this::fillStatus);

        // 类型筛选
        if (type != null && !type.isEmpty()) {
            all = all.stream()
                    .filter(a -> type.equals(a.getType()))
                    .collect(Collectors.toList());
        }

        // 关键词搜索（匹配活动名或IP名）
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim().toLowerCase();
            all = all.stream()
                    .filter(a -> (a.getTitle() != null && a.getTitle().toLowerCase().contains(kw))
                            || (a.getIpName() != null && a.getIpName().toLowerCase().contains(kw)))
                    .collect(Collectors.toList());
        }

        // 日期筛选：活动时间范围与选中日期有交集
        if (date != null && !date.isEmpty()) {
            try {
                LocalDate selected = LocalDate.parse(date);
                all = all.stream()
                        .filter(a -> {
                            LocalDate start = a.getStartTime().toLocalDate();
                            LocalDate end = a.getEndTime().toLocalDate();
                            return !selected.isBefore(start) && !selected.isAfter(end);
                        })
                        .collect(Collectors.toList());
            } catch (Exception e) {
                // 日期格式异常时忽略筛选，返回全部
                log.warn("日期筛选格式异常，date={}", date, e);
            }
        }

        // 商家关联筛选：反查 storeIds 包含 storeId 的活动
        if (storeId != null) {
            all = all.stream()
                    .filter(a -> a.getStoreIds() != null && a.getStoreIds().contains(storeId))
                    .collect(Collectors.toList());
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

        return PageResult.of(pageList, total, (long) p, (long) s);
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

    @Override
    public ActivityVO detail(Long id, Long userId) {
        log.info("活动详情查询: id={}, userId={}", id, userId);
        ActivityVO result = null;
        if (id != null && id == 1L) {
            ActivityVO detail = MockJsonUtil.readData("activity_detail_1.json", ActivityVO.class);
            if (detail != null) {
                fillStatus(detail);
                result = detail;
            }
        }
        if (result == null) {
            List<ActivityVO> list = MockJsonUtil.readList("activities.json", ActivityVO.class);
            list.forEach(this::fillStatus);
            result = list.stream()
                    .filter(a -> a.getId() != null && a.getId().equals(id))
                    .findFirst()
                    .orElse(null);
        }
        // 填充参与商家列表
        fillStores(result);
        // 填充活动关联商品（仅市集/快闪/签售类型）
        fillActivityProducts(result);
        return result;
    }

    /**
     * 填充参与商家列表（根据 storeIds 反查 stores.json）
     */
    private void fillStores(ActivityVO activity) {
        if (activity == null) {
            return;
        }
        if (activity.getStoreIds() == null || activity.getStoreIds().isEmpty()) {
            activity.setStores(new ArrayList<>());
            return;
        }
        List<StoreVO> allStores = MockJsonUtil.readList("stores.json", StoreVO.class);
        List<StoreVO> stores = allStores.stream()
                .filter(s -> s.getId() != null && activity.getStoreIds().contains(s.getId()))
                .collect(Collectors.toList());
        activity.setStores(stores);
    }

    /**
     * 填充活动关联商品
     * 仅市集/快闪/签售类型活动展示，按关联商家商品 heatScore 降序取前 4
     */
    private void fillActivityProducts(ActivityVO activity) {
        if (activity == null) {
            return;
        }
        // 仅这三种类型填充活动商品
        String type = activity.getType();
        if (!"市集".equals(type) && !"快闪".equals(type) && !"签售".equals(type)) {
            activity.setActivityProducts(new ArrayList<>());
            return;
        }
        if (activity.getStoreIds() == null || activity.getStoreIds().isEmpty()) {
            activity.setActivityProducts(new ArrayList<>());
            return;
        }
        List<ProductVO> allProducts = MockJsonUtil.readList("products.json", ProductVO.class);
        List<ProductVO> products = allProducts.stream()
                .filter(p -> p.getStoreId() != null && activity.getStoreIds().contains(p.getStoreId()))
                .sorted(Comparator.comparing(ProductVO::getHeatScore,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(4)
                .collect(Collectors.toList());
        activity.setActivityProducts(products);
    }

    @Override
    public void signup(Long id, Long userId, SignupReq req) {
        log.info("用户{}报名活动{}, dates={}", userId, id, req == null ? null : req.getDates());

        // 查是否已报名（uk_user_activity 保证唯一）
        UserActivitySignup exist = userActivitySignupMapper.selectOne(
                new LambdaQueryWrapper<UserActivitySignup>()
                        .eq(UserActivitySignup::getUserId, userId)
                        .eq(UserActivitySignup::getActivityId, id));

        // 合并预约日期：旧日期 ∪ 新日期，去重保序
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
    }

    /**
     * 合并新旧预约日期，去重并按字符串升序排列
     */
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
