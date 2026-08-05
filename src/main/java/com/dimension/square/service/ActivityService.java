package com.dimension.square.service;

import com.dimension.square.common.PageResult;
import com.dimension.square.dto.SignupReq;
import com.dimension.square.vo.ActivityVO;
import java.util.List;

public interface ActivityService {

    /**
     * 活动列表查询
     *
     * @param type    活动类型（快闪/宅舞/签售/市集/观影/展览/庆典），为空查全部
     * @param keyword 搜索关键词（活动名/IP名），为空不筛选
     * @param dates   日期列表（yyyy-MM-dd，逗号分隔，多选或关系），为空不筛选
     * @param storeId 商家 ID（反查参与该商家的活动），为空不筛选
     * @param page    当前页
     * @param size    每页条数
     */
    PageResult<ActivityVO> list(String type, String keyword, String dates, Long storeId,
                                 Integer page, Integer size);

    ActivityVO detail(Long id, Long userId);

    /**
     * 获取所有有效活动的日期集合（用于月历标记）
     * @return yyyy-MM-dd 字符串数组
     */
    List<String> listActivityDates();

    /**
     * 活动报名（幂等：已报名则合并预约日期）
     */
    void signup(Long id, Long userId, SignupReq req);

    /**
     * 修复 B6：查询当前用户对某活动的预约日期
     * @return 预约日期数组，未报名返回空列表
     */
    List<String> getSignupDates(Long id, Long userId);

    /**
     * 修复 B6/I1：取消活动报名（delete + signup_count-1 + 清详情缓存）
     */
    void cancelSignup(Long id, Long userId);
}
