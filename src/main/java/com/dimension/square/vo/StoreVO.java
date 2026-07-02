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

    /** 楼层，如 "3F" */
    private String floor;
    /** 楼层位置编号，如 "A08" */
    private String position;
    /** 楼层+编号组合，如 "3F-A08" */
    private String locationLabel;

    /** 评分 1-5 */
    private Double rating;
    /** 总销量 */
    private Integer sales;
    /** 距离（米） */
    private Integer distance;
    /** 在售商品数 */
    private Integer productCount;
    /** 热度 */
    private Integer heatScore;

    /** IP 标签 */
    private List<String> ipTags;
    /** 品类标签 */
    private List<String> typeTags;
    /** 通用标签 */
    private List<String> tags;

    /** 店铺图片组（详情页展示） */
    private List<String> images;
    /** 相关推荐（商品/活动） */
    private List<RelatedItemVO> relatedItems;

    /** 橱窗商品 ID 列表 */
    private List<Long> hotProductIds;
    /** 橱窗商品封面图（前端直接展示，减少请求） */
    private List<String> hotProductCovers;

    /** 是否新入驻 */
    private Boolean isNew;
    /** 是否推荐 */
    private Boolean isRecommended;

    private LocalDateTime createTime;
}
