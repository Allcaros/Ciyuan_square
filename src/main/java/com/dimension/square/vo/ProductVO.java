package com.dimension.square.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.Data;

/**
 * 商品 VO
 */
@Data
public class ProductVO {

    private Long id;
    private String name;
    private String description;
    private String cover;
    private List<String> images;
    private Long ipId;
    private String ipName;
    private Long storeId;
    private String storeName;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stock;
    private Integer sales;
    private Integer heatScore;
    private LocalDateTime createTime;

    private List<Map<String, String>> specs;
    private List<String> tags;
    private List<RelatedItemVO> relatedItems;
    private List<RelatedItemVO> sameTypeProducts;
    private List<RelatedItemVO> sameIpProducts;

    /**
     * 商品类型：figure 手办 / badge 徽章 / standee 立牌 / plush 毛绒 / bag 周边包 / cosplay 演出服 / blindbox 盲盒
     */
    private String type;

    /**
     * 库存状态：in_stock 现货 / preorder 预售 / low_stock 即将售罄 / out_of_stock 缺货
     */
    private String stockStatus;

    /**
     * 发售方式：normal 正常 / limited 限定 / lucky 抽选 / raffle 抽奖
     */
    private String saleMethod;

    /**
     * 是否限定
     */
    private Boolean isLimited;

    /**
     * 标签：新品 / 热销
     */
    private String tag;
}
