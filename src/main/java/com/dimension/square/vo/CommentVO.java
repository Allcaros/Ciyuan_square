package com.dimension.square.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 评论 VO
 * 两层嵌套：根评论带 replies 列表（一层回复），回复无 replies
 * liked: 当前用户是否已点赞
 */
@Data
public class CommentVO {

    private Long id;
    private Long userId;
    private String username;
    private String avatar;

    private String targetType;
    private Long targetId;

    /** 父评论ID, 0为顶级评论 */
    private Long parentId;
    /** 根评论ID, 0=顶级评论 */
    private Long rootId;
    /** 被@回复人ID */
    private Long replyToUserId;
    /** 被@回复人昵称（视觉层伪多级展示用） */
    private String replyToUsername;

    private String content;
    /** 梗评标签: 夯/顶级/乐/NPC/寄/拉完了 */
    private String tag;

    private Integer likeCount;
    private Integer replyCount;
    /** 当前用户是否已点赞 */
    private Boolean liked;

    private LocalDateTime createTime;

    /** 一层回复列表（仅根评论带） */
    private List<CommentVO> replies;
}
