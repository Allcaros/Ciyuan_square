package com.dimension.square.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserRegisterReq {

    @NotBlank
    @Size(min = 4, max = 32, message = "用户名长度4-32位")
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "用户名只能包含字母、数字、下划线")
    private String username;

    @NotBlank
    @Size(min = 6, max = 32, message = "密码长度6-32位")
    private String password;

    /** 昵称，选填，不填默认用用户名 */
    @Size(max = 32, message = "昵称最长32位")
    private String nickname;

    /** 手机号，选填 */
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
}
