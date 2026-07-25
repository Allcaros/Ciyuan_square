package com.dimension.square.vo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 用户信息 VO
 */
@Data
public class UserVO {

    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    private String email;
    private String phone;
    private Integer gender;
    /** 个人简介（v2 扩展） */
    private String bio;
    /** 生日（v2 扩展） */
    private LocalDate birthday;
    private LocalDateTime lastLoginTime;
    private LocalDateTime createTime;

    private String token;

    /** 兴趣档案 */
    private InterestProfile interest;

    /**
     * 兴趣档案（四维度）
     */
    @Data
    public static class InterestProfile {
        /** 感兴趣的 IP（官方库） */
        private List<String> ipTags;
        /** 常逛楼层 */
        private List<String> floors;
        /** 关注品类 */
        private List<String> categoryTags;
        /** 自定义 IP */
        private List<String> customIps;
    }
}
