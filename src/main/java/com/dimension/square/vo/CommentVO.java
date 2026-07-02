package com.dimension.square.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class CommentVO {

    private Long id;
    private Long userId;
    private String username;
    private String avatar;
    private String targetType;
    private Long targetId;
    private String content;
    private Integer rating;
    private LocalDateTime createdAt;
}
