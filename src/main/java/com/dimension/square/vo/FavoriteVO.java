package com.dimension.square.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class FavoriteVO {

    private Long id;
    private String targetType;
    private Long targetId;
    private String title;
    private String cover;
    private LocalDateTime createdAt;
}
