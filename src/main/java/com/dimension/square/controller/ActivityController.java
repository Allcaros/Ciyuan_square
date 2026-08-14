package com.dimension.square.controller;

import com.dimension.square.annotation.RequireLogin;
import com.dimension.square.common.PageResult;
import com.dimension.square.common.Result;
import com.dimension.square.dto.SignupReq;
import com.dimension.square.service.ActivityService;
import com.dimension.square.util.UserContext;
import com.dimension.square.vo.ActivityVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import java.util.List;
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

@RestController
@RequestMapping("/api/activities")
@RequiredArgsConstructor
@Validated
@Tag(name = "活动管理", description = "活动列表、详情、报名相关接口")
public class ActivityController {

    private final ActivityService activityService;

    @GetMapping
    @Operation(summary = "活动列表（支持类型筛选、关键词搜索、日期筛选、商家关联筛选、排序）")
    public Result<PageResult<ActivityVO>> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword,
            @Parameter(description = "日期列表（yyyy-MM-dd，逗号分隔，多选或关系）") @RequestParam(required = false) String dates,
            @RequestParam(required = false) Long storeId,
            @Parameter(description = "排序：heat=热度（默认），time=时间优先，latest=最新发布") @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") @Max(value = 100, message = "每页条数不能超过100") Integer size) {
        return Result.success(activityService.list(type, keyword, dates, storeId, sort, page, size));
    }

    @GetMapping("/dates")
    @Operation(summary = "获取所有有效活动的日期集合（用于月历标记）")
    public Result<List<String>> dates() {
        return Result.success(activityService.listActivityDates());
    }

    @GetMapping("/{id}")
    @Operation(summary = "活动详情")
    public Result<ActivityVO> detail(@PathVariable Long id) {
        return Result.success(activityService.detail(id, UserContext.getUserId()));
    }

    @PostMapping("/{id}/signup")
    @RequireLogin
    @Operation(summary = "活动报名（幂等：已报名则合并预约日期）")
    public Result<Void> signup(@PathVariable Long id, @Valid @RequestBody(required = false) SignupReq req) {
        activityService.signup(id, UserContext.getUserId(), req);
        return Result.success();
    }

    @GetMapping("/{id}/signup")
    @RequireLogin
    @Operation(summary = "查询当前用户对某活动的预约日期（修复 B6）")
    public Result<List<String>> getSignupDates(@PathVariable Long id) {
        return Result.success(activityService.getSignupDates(id, UserContext.getUserId()));
    }

    @DeleteMapping("/{id}/signup")
    @RequireLogin
    @Operation(summary = "取消活动报名（支持部分取消指定日期，回减 signup_count，修复 B6/I1）")
    public Result<Void> cancelSignup(@PathVariable Long id,
                                      @RequestBody(required = false) SignupReq req) {
        activityService.cancelSignup(id, UserContext.getUserId(),
                req == null ? null : req.getDates());
        return Result.success();
    }
}
