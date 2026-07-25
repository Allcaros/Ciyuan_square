package com.dimension.square.controller;

import com.dimension.square.annotation.RequireLogin;
import com.dimension.square.common.PageResult;
import com.dimension.square.common.Result;
import com.dimension.square.dto.CommentCreateReq;
import com.dimension.square.service.CommentService;
import com.dimension.square.util.UserContext;
import com.dimension.square.vo.CommentVO;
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
@RequestMapping("/api/comments")
@RequiredArgsConstructor
@Validated
@Tag(name = "评价管理", description = "评价列表、发表评价相关接口（预留）")
public class CommentController {

    private final CommentService commentService;

    @GetMapping
    @Operation(summary = "评价列表")
    public Result<PageResult<CommentVO>> list(
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) Long targetId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") @Max(value = 100, message = "每页条数不能超过100") Integer size) {
        return Result.success(commentService.list(targetType, targetId, page, size));
    }

    @PostMapping
    @RequireLogin
    @Operation(summary = "发表评价")
    public Result<CommentVO> create(@Valid @RequestBody CommentCreateReq req) {
        return Result.success(commentService.create(UserContext.getUserId(), req));
    }
}
