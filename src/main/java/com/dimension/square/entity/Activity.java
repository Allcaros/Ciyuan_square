package com.dimension.square.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 活动表
 */
@Data
@TableName("activity")
public class Activity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String subtitle;

    private String cover;

    @TableField("activity_type")
    private String activityType;

    /** 报名总名额（migration_v1 新增） */
    @TableField("total_limit")
    private Integer totalLimit;

    /** 已报名人数（migration_v1 新增） */
    @TableField("signup_count")
    private Integer signupCount;

    @TableField("start_time")
    private LocalDateTime startTime;

    @TableField("end_time")
    private LocalDateTime endTime;

    private String location;

    private String content;

    /** 活动详细介绍（migration_v1 新增） */
    private String description;

    /** 活动图片组 JSON 数组（migration_v1 新增） */
    private String images;

    /** 活动亮点标签 JSON 数组（migration_v1 新增） */
    private String tags;

    @TableField("organizer")
    private String organizer;

    @TableField("heat_score")
    private Integer heatScore;

    private Integer status;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;

}
