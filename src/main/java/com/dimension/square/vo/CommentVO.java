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
    /** 修复 I21：与实体/DB 对齐，统一用 score */
    private Integer score;
    private LocalDateTime createdAt;
}
