package com.dimension.square.vo;

import lombok.Data;

@Data
public class RouteVO {

    private Long storeId;
    private String startPoint;
    private String endPoint;
    private String routeText;
}
