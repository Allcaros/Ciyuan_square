package com.dimension.square.vo;

import java.util.List;
import java.util.Map;
import lombok.Data;

@Data
public class HomeRecommendVO {

    private List<ActivityVO> activities;
    private List<ProductVO> products;
    private List<StoreVO> stores;

    private List<BannerVO> banners;
    private List<ActivityVO> hotActivities;
    private List<ProductVO> hotProducts;
    private List<StoreVO> recommendedStores;
    private List<Map<String, Object>> news;
}
