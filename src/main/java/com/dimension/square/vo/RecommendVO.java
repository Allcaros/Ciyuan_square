package com.dimension.square.vo;

import lombok.Data;

/**
 * 推荐结果 VO
 */
@Data
public class RecommendVO {

    private Long id;
    private String targetType;
    private String title;
    private String cover;
    private String reason;
    private Integer heatScore;

}
