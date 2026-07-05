package com.dimension.square.service;

import com.dimension.square.common.PageResult;
import com.dimension.square.dto.SignupReq;
import com.dimension.square.vo.ActivityVO;

public interface ActivityService {

    /**
     * 活动列表查询
     *
     * @param type    活动类型（快闪/宅舞/签售/市集/观影/展览/庆典），为空查全部
     * @param keyword 搜索关键词（活动名/IP名），为空不筛选
     * @param date    日期筛选 yyyy-MM-dd，为空不筛选
     * @param storeId 商家 ID（反查参与该商家的活动），为空不筛选
     * @param sort    排序：heat-热度优先(默认) / time-时间优先 / latest-最新发布
     * @param page    当前页
     * @param size    每页条数
     */
    PageResult<ActivityVO> list(String type, String keyword, String date, Long storeId, String sort,
                                 Integer page, Integer size);

    ActivityVO detail(Long id, Long userId);

    /**
     * 获取所有有效活动的日期集合（用于月历标记）
     * @return yyyy-MM-dd 字符串列表
     */
    java.util.List<String> activityDates();

    /**
     * 活动报名（幂等：已报名则合并预约日期）
     */
    void signup(Long id, Long userId, SignupReq req);

    /**
     * 取消报名（支持取消整个活动或特定日期）
     * @param id       活动 ID
     * @param userId   用户 ID
     * @param dates    要取消的日期集合；为空则取消整个报名
     */
    void cancelSignup(Long id, Long userId, java.util.List<String> dates);

    /**
     * 查询当前用户在该活动的已报名日期
     */
    java.util.List<String> getSignupDates(Long id, Long userId);
}
