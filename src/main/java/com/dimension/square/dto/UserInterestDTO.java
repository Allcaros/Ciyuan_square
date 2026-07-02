package com.dimension.square.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 用户兴趣标签 DTO
 */
@Data
public class UserInterestDTO {

    @NotEmpty(message = "兴趣标签不能为空")
    private List<String> tags;

}
