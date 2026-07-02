package com.dimension.square.vo;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 活动 VO
 */
@Data
public class ActivityVO {

    private Long id;
    private String title;
    private String subtitle;
    private String cover;
    private String type;
    private String ipName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String location;
    private String organizer;
    private Integer heatScore;
    private LocalDateTime createTime;

    /** 活动状态：ongoing-进行中 / upcoming-即将开始 / ended-已结束 */
    private String status;

    private Integer signupCount;
    private Integer totalLimit;
    private String description;
    private List<String> images;
    private List<String> tags;
    private List<RelatedItemVO> relatedItems;

    /** 参与该活动的商家 ID 列表（用于活动-商家双向关联） */
    private List<Long> storeIds;

    /** 参与该活动的商家列表（仅详情接口返回，列表接口不填充） */
    private List<StoreVO> stores;

    /** 活动关联商品（仅市集/快闪/签售类型填充，按 heatScore 降序取前 4） */
    private List<ProductVO> activityProducts;
}
