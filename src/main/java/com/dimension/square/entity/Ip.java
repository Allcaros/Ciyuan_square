package com.dimension.square.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * IP（作品/知识产权）表
 */
@Data
@TableName("ip")
public class Ip {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    @TableField("name_en")
    private String nameEn;

    private String description;

    private String cover;

    @TableField("category_id")
    private Long categoryId;

    @TableField("category_name")
    private String categoryName;

    @TableField("producer")
    private String producer;

    @TableField("release_time")
    private LocalDateTime releaseTime;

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
