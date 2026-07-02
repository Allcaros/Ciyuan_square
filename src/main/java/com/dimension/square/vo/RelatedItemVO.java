package com.dimension.square.vo;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class RelatedItemVO {

    private Long id;
    private String title;
    private String name;
    private String cover;
    private String type;
    private BigDecimal price;
}
