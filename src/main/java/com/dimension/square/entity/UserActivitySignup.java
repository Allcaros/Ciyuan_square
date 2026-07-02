package com.dimension.square.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户活动报名表
 */
@Data
@TableName("user_activity_signup")
public class UserActivitySignup {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("activity_id")
    private Long activityId;

    /** 预约日期 JSON 数组，如 ["2026-07-01","2026-07-02"] */
    @TableField("signup_dates")
    private String signupDates;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
