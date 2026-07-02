package com.dimension.square.vo;

import lombok.Data;

@Data
public class BannerVO {

    private Long id;
    private String title;
    private String cover;
    private String image;
    private String link;
    private String type;
    private Long targetId;
    private String ipTag;
    private Integer sortOrder;
}
