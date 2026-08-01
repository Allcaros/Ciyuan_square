package com.dimension.square.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论表
 * target_type: PRODUCT/ACTIVITY/STORE
 * 两层嵌套：parent_id=0 为根评论，非 0 为回复；root_id 指向根评论便于聚合
 * tag: 梗评标签（夯/顶级/乐/NPC/寄/拉完了），替代原 score 星级
 */
@Data
@TableName("comment")
public class Comment {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("target_type")
    private String targetType;

    @TableField("target_id")
    private Long targetId;

    /** 父评论ID, 0为顶级评论 */
    @TableField("parent_id")
    private Long parentId;

    /** 根评论ID, 0=顶级评论（回复时填根评论ID，方便按根聚合） */
    @TableField("root_id")
    private Long rootId;

    /** 被@回复人ID */
    @TableField("reply_to_user_id")
    private Long replyToUserId;

    private String content;

    /** 梗评标签: 夯/顶级/乐/NPC/寄/拉完了 */
    private String tag;

    /** 旧星级字段（迁移后保留，业务不再使用） */
    private Integer score;

    @TableField("like_count")
    private Integer likeCount;

    @TableField("reply_count")
    private Integer replyCount;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;

}
