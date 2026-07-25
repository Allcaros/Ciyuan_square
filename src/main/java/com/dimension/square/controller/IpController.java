package com.dimension.square.controller;

import com.dimension.square.common.Result;
import com.dimension.square.entity.Ip;
import com.dimension.square.service.IpService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * IP 列表接口（兴趣档案选择用）
 */
@RestController
@RequestMapping("/api/ips")
@RequiredArgsConstructor
@Tag(name = "IP管理", description = "IP列表查询，用于兴趣档案选择")
public class IpController {

    private final IpService ipService;

    @GetMapping
    @Operation(summary = "获取IP列表", description = "按热度返回IP列表，支持按分类筛选")
    public Result<List<Ip>> list(@RequestParam(required = false) String category) {
        return Result.success(ipService.list(category));
    }

    @GetMapping("/categories")
    @Operation(summary = "获取IP分类列表")
    public Result<List<String>> categories() {
        return Result.success(ipService.categories());
    }
}
