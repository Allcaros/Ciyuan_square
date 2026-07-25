package com.dimension.square.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 活动报名请求
 * dates 为用户选择的预约日期字符串数组（yyyy-MM-dd），可为空，最多 7 天
 */
@Data
public class SignupReq {

    /** 预约日期数组，如 ["2026-07-01","2026-07-02"]，最多 7 天 */
    @Size(max = 7, message = "预约日期最多选择7天")
    private List<@Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "日期格式必须为 yyyy-MM-dd") String> dates;
}
