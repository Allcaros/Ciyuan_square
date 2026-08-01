package com.dimension.square.controller;

import com.dimension.square.annotation.RequireLogin;
import com.dimension.square.comment.EmojiMetaLoader;
import com.dimension.square.common.PageResult;
import com.dimension.square.common.Result;
import com.dimension.square.dto.CommentCreateReq;
import com.dimension.square.service.CommentLikeService;
import com.dimension.square.service.CommentService;
import com.dimension.square.util.UserContext;
import com.dimension.square.vo.CommentVO;
import com.dimension.square.vo.EmojiVO;
import com.dimension.square.vo.TagStatVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
@Validated
@Tag(name = "评论管理", description = "评论列表、发表、点赞、梗评统计、表情包")
public class CommentController {

    private final CommentService commentService;
    private final CommentLikeService commentLikeService;
    private final EmojiMetaLoader emojiMetaLoader;

    @GetMapping
    @Operation(summary = "评论列表（两层嵌套，未登录可看）")
    public Result<PageResult<CommentVO>> list(
            @RequestParam String targetType,
            @RequestParam Long targetId,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") @Max(100) Integer size) {
        return Result.success(commentService.list(targetType, targetId, sort, page, size));
    }

    @PostMapping
    @RequireLogin
    @Operation(summary = "发表评论/回复")
    public Result<CommentVO> create(@Valid @RequestBody CommentCreateReq req) {
        return Result.success(commentService.create(UserContext.getUserId(), req));
    }

    @DeleteMapping("/{id}")
    @RequireLogin
    @Operation(summary = "删除评论（只能删自己的，有回复的保留占位）")
    public Result<Void> delete(@PathVariable Long id) {
        commentService.delete(UserContext.getUserId(), id);
        return Result.success();
    }

    @PostMapping("/{id}/like")
    @RequireLogin
    @Operation(summary = "点赞/取消点赞（toggle，双击场景前端调用同接口）")
    public Result<Boolean> like(@PathVariable Long id) {
        return Result.success(commentLikeService.toggleLike(UserContext.getUserId(), id));
    }

    @GetMapping("/tag-stats")
    @Operation(summary = "梗评分布统计（6 档）")
    public Result<List<TagStatVO>> tagStats(
            @RequestParam String targetType,
            @RequestParam Long targetId) {
        return Result.success(commentService.tagStats(targetType, targetId));
    }

    @GetMapping("/emojis")
    @Operation(summary = "可用表情包列表（评论插入用，自动扫描目录）")
    public Result<List<EmojiVO>> emojis() {
        List<EmojiVO> list = emojiMetaLoader.getEmojiList().stream()
                .map(e -> new EmojiVO(e.key(), e.label(), e.url()))
                .toList();
        return Result.success(list);
    }
}
