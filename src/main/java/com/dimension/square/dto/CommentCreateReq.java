package com.dimension.square.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CommentCreateReq {

    @NotBlank
    @Pattern(regexp = "PRODUCT|STORE|ACTIVITY", message = "targetType 只能是 PRODUCT/STORE/ACTIVITY")
    private String targetType;

    @NotNull
    @Min(1)
    private Long targetId;

    @NotBlank
    @Size(max = 500, message = "评价内容不能超过500字")
    private String content;

    /** 修复 I21：DTO 字段名与实体/DB 对齐，统一用 score */
    @Min(value = 1, message = "评分最小1") @Max(value = 5, message = "评分最大5")
    private Integer score;
}
