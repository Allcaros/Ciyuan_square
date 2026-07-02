package com.dimension.square.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 足迹写入请求
 * 同一目标重复访问只更新时间，不重复插入
 */
@Data
public class FootprintReq {

    @NotBlank
    @Pattern(regexp = "IP|ACTIVITY|PRODUCT|STORE", message = "targetType 仅支持 IP/ACTIVITY/PRODUCT/STORE")
    private String targetType;

    @NotNull
    private Long targetId;

    private String targetTitle;

    private String targetCover;
}
