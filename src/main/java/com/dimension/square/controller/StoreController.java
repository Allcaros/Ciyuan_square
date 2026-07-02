package com.dimension.square.controller;

import com.dimension.square.common.PageResult;
import com.dimension.square.common.Result;
import com.dimension.square.service.StoreService;
import com.dimension.square.vo.StoreVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stores")
@RequiredArgsConstructor
@Validated
@Tag(name = "商家管理", description = "商家列表、详情相关接口")
public class StoreController {

    private final StoreService storeService;

    @GetMapping
    @Operation(summary = "商家列表")
    public Result<PageResult<StoreVO>> list(
            @Parameter(description = "搜索关键字（店名/描述/IP）") @RequestParam(required = false) String keyword,
            @Parameter(description = "IP标签，如 原神/咒术回战") @RequestParam(required = false) String ipTag,
            @Parameter(description = "楼层，如 F1/F2/F3") @RequestParam(required = false) String floor,
            @Parameter(description = "排序：heat(热度)/rating(评分)/sales(销量)/distance(距离)/latest(最新)")
            @RequestParam(required = false) String sort,
            @Parameter(description = "快捷入口：recommended(推荐)/new(新入驻)/followed(关注)")
            @RequestParam(required = false) String entry,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") @Max(value = 100, message = "每页条数不能超过100") Integer size) {
        return Result.success(storeService.list(keyword, ipTag, floor, sort, entry, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "商家详情")
    public Result<StoreVO> detail(@Parameter(description = "商家ID") @PathVariable Long id) {
        return Result.success(storeService.detail(id));
    }
}
