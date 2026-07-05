package com.dimension.square.controller;

import com.dimension.square.annotation.RequireLogin;
import com.dimension.square.common.PageResult;
import com.dimension.square.common.Result;
import com.dimension.square.service.ProductService;
import com.dimension.square.util.UserContext;
import com.dimension.square.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商品接口
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Validated
@Tag(name = "商品管理", description = "商品列表、详情、收藏相关接口")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "商品列表")
    public Result<PageResult<ProductVO>> list(
            @Parameter(description = "搜索关键词（商品名称/IP名称）") @RequestParam(required = false) String keyword,
            @Parameter(description = "分类 Tab（关注/推荐/手办/娃衣/谷圈/潮玩）") @RequestParam(required = false) String category,
            @Parameter(description = "IP 名称（全部/原神/初音未来/...）") @RequestParam(required = false) String ipName,
            @Parameter(description = "商品类型（figure/badge/standee/plush/bag/cosplay/blindbox）") @RequestParam(required = false) String type,
            @Parameter(description = "库存状态（in_stock/preorder/low_stock/out_of_stock）") @RequestParam(required = false) String stockStatus,
            @Parameter(description = "是否限定 true/false") @RequestParam(required = false) Boolean isLimited,
            @Parameter(description = "商家 ID（筛选某店铺的商品）") @RequestParam(required = false) Long storeId,
            @Parameter(description = "最低价格") @RequestParam(required = false) java.math.BigDecimal minPrice,
            @Parameter(description = "最高价格") @RequestParam(required = false) java.math.BigDecimal maxPrice,
            @Parameter(description = "排序：default/sales/price_asc/price_desc/latest") @RequestParam(required = false) String sort,
            @Parameter(description = "页码（从1开始）") @RequestParam(defaultValue = "1") Integer page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") @Max(value = 100, message = "每页条数不能超过100") Integer size) {
        return Result.success(productService.list(keyword, category, ipName, type, stockStatus,
                isLimited, storeId, minPrice, maxPrice, sort, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "商品详情")
    public Result<ProductVO> detail(@PathVariable Long id) {
        return Result.success(productService.detail(id, UserContext.getUserId()));
    }

    @PostMapping("/{id}/favorite")
    @RequireLogin
    @Operation(summary = "收藏商品")
    public Result<Void> favorite(@PathVariable Long id) {
        productService.favorite(id, UserContext.getUserId());
        return Result.success();
    }
}
