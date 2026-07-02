package com.dimension.square.controller;

import com.dimension.square.common.Result;
import com.dimension.square.service.RecommendService;
import com.dimension.square.util.UserContext;
import com.dimension.square.vo.HomeRecommendVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recommend")
@RequiredArgsConstructor
@Tag(name = "推荐管理", description = "首页推荐相关接口")
public class RecommendController {

    private final RecommendService recommendService;

    @GetMapping("/home")
    @Operation(summary = "首页推荐", description = "公开接口，未登录返回热点推荐")
    public Result<HomeRecommendVO> home() {
        return Result.success(recommendService.home(UserContext.getUserId()));
    }
}
