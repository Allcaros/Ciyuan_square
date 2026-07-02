package com.dimension.square.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserRegisterReq {

    @NotBlank
    @Size(min = 4, max = 32, message = "用户名长度4-32位")
    private String username;

    @NotBlank
    @Size(min = 6, max = 32, message = "密码长度6-32位")
    private String password;

    @NotBlank
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    private String nickname;
}
