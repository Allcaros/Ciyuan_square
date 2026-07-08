package com.dimension.square.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 店铺表
 */
@Data
@TableName("store")
public class Store {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    private String name;

    private String logo;

    /** 店铺门面图（migration_v1 新增） */
    private String banner;

    /** 营业时间，如 10:00-22:00（migration_v1 新增） */
    @TableField("business_hours")
    private String businessHours;

    /** 评分 0-5（migration_v1 新增） */
    private java.math.BigDecimal rating;

    /** 楼层：LG/UG/F1/F2（migration_v1 新增） */
    private String floor;

    /** 位置编号如 LG-08（migration_v1 新增） */
    private String position;

    /** 店铺分类（migration_v1 新增） */
    private String category;

    /** IP 标签 JSON 数组（migration_v1 新增） */
    @TableField("ip_tags")
    private String ipTags;

    /** 是否推荐 0/1（migration_v1 新增） */
    @TableField("is_recommended")
    private Integer isRecommended;

    private String description;

    private String address;

    private String phone;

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
