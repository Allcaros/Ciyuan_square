package com.dimension.square.controller;

import com.dimension.square.annotation.RequireLogin;
import com.dimension.square.common.PageResult;
import com.dimension.square.common.Result;
import com.dimension.square.dto.OrderCreateReq;
import com.dimension.square.service.OrderService;
import com.dimension.square.util.UserContext;
import com.dimension.square.vo.OrderVO;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Validated
@Tag(name = "订单管理", description = "订单创建、列表相关接口（预留）")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @RequireLogin
    @Operation(summary = "创建订单")
    public Result<OrderVO> create(@Valid @RequestBody OrderCreateReq req) {
        return Result.success(orderService.create(UserContext.getUserId(), req));
    }

    @GetMapping
    @RequireLogin
    @Operation(summary = "我的订单")
    public Result<PageResult<OrderVO>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") @Max(value = 100, message = "每页条数不能超过100") Integer size) {
        return Result.success(orderService.list(UserContext.getUserId(), page, size));
    }
}
