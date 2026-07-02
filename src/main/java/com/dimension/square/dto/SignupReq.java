package com.dimension.square.dto;

import lombok.Data;

import java.util.List;

/**
 * 活动报名请求
 * dates 为用户选择的预约日期字符串数组（yyyy-MM-dd），可为空
 */
@Data
public class SignupReq {

    /** 预约日期数组，如 ["2026-07-01","2026-07-02"] */
    private List<String> dates;
}
