package com.dimension.square.vo;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 店铺 VO
 */
@Data
public class StoreVO {

    private Long id;
    private String name;
    private String logo;
    private String banner;
    private String description;
    private String address;
    private String phone;
    private String businessHours;

    /** 楼层，如 "LG"/"UG"/"F1"/"F2" */
    private String floor;
    /** 楼层位置编号，如 "LG-01" */
    private String position;
    /** 楼层+编号组合，如 "LG-01" */
    private String locationLabel;

    /** 评分 1-5 */
    private Double rating;
    /** 在售商品数 */
    private Integer productCount;
    /** 热度 */
    private Integer heatScore;

    /** IP 标签 */
    private List<String> ipTags;

    /** 橱窗商品 ID 列表 */
    private List<Long> hotProductIds;
    /** 橱窗商品封面图（前端直接展示，减少请求） */
    private List<String> hotProductCovers;

    /** 是否新入驻（按 createTime 派生，30 天内） */
    private Boolean isNew;
    /** 是否推荐 */
    private Boolean isRecommended;

    private LocalDateTime createTime;
}
