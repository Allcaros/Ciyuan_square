package com.dimension.square.vo;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 我的报名活动 VO
 */
@Data
public class SignupVO {

    private Long id;
    private Long activityId;
    /** 预约日期数组 */
    private List<String> dates;
    private LocalDateTime createdAt;
}
