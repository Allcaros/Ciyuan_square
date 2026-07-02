package com.dimension.square.dto;

import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;

/**
 * 兴趣档案设置请求
 */
@Data
public class InterestReq {

    /** 感兴趣的 IP（来自官方 IP 库） */
    @Size(max = 20, message = "IP标签数量不能超过20个")
    private List<String> ipTags;

    /** 常逛楼层 */
    @Size(max = 10, message = "楼层数量不能超过10个")
    private List<String> floors;

    /** 关注品类 */
    @Size(max = 20, message = "品类数量不能超过20个")
    private List<String> categoryTags;

    /** 自定义 IP（不在官方库的小众 IP） */
    @Size(max = 20, message = "自定义IP数量不能超过20个")
    private List<String> customIps;
}
