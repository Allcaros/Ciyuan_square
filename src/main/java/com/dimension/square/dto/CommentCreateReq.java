package com.dimension.square.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发表评论请求
 * tag: 梗评标签，必填，枚举校验
 * parentId: 0/null=根评论，非0=回复
 * replyToUserId: 回复某人时传（@某人）
 */
@Data
public class CommentCreateReq {

    @NotBlank
    @Pattern(regexp = "PRODUCT|ACTIVITY|STORE", message = "targetType 只能是 PRODUCT/ACTIVITY/STORE")
    private String targetType;

    @NotNull
    @Min(1)
    private Long targetId;

    @NotBlank
    @Size(max = 200, message = "评论内容不能超过200字")
    private String content;

    @NotBlank
    @Pattern(regexp = "夯|顶级|乐|NPC|寄|拉完了", message = "tag 只能是 夯/顶级/乐/NPC/寄/拉完了")
    private String tag;

    /** 父评论ID, 0/null=根评论 */
    private Long parentId;

    /** 被@回复人ID，回复时传 */
    private Long replyToUserId;
}
