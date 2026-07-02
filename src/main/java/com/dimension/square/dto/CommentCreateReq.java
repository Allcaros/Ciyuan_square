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
    @Pattern(regexp = "product|store|activity", message = "targetType 只能是 product/store/activity")
    private String targetType;

    @NotNull
    @Min(1)
    private Long targetId;

    @NotBlank
    @Size(max = 500, message = "评价内容不能超过500字")
    private String content;

    @Min(value = 1, message = "评分最小1") @Max(value = 5, message = "评分最大5")
    private Integer rating;
}
