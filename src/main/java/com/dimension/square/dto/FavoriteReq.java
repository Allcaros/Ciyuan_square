package com.dimension.square.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 收藏写入请求
 * targetType + targetId 由前端传入，title/cover 为快照字段，便于"我的收藏"列表展示
 */
@Data
public class FavoriteReq {

    @NotBlank
    @Pattern(regexp = "IP|ACTIVITY|PRODUCT|STORE", message = "targetType 仅支持 IP/ACTIVITY/PRODUCT/STORE")
    private String targetType;

    @NotNull
    private Long targetId;

    private String targetTitle;

    private String targetCover;
}
