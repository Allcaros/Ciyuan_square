package com.dimension.square.controller;

import com.dimension.square.annotation.RequireLogin;
import com.dimension.square.common.Result;
import com.dimension.square.dto.FavoriteReq;
import com.dimension.square.dto.FootprintReq;
import com.dimension.square.dto.InterestReq;
import com.dimension.square.dto.SendCodeReq;
import com.dimension.square.dto.SmsLoginReq;
import com.dimension.square.dto.UserLoginReq;
import com.dimension.square.dto.UserRegisterReq;
import com.dimension.square.service.UserService;
import com.dimension.square.util.UserContext;
import com.dimension.square.vo.FavoriteVO;
import com.dimension.square.vo.FootprintVO;
import com.dimension.square.vo.SignupVO;
import com.dimension.square.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "用户管理", description = "注册、登录、用户信息、收藏、足迹相关接口")
public class UserController {

    private final UserService userService;

    @PostMapping("/register")
    @Operation(summary = "用户注册")
    public Result<UserVO> register(@Valid @RequestBody UserRegisterReq req) {
        return Result.success(userService.register(req));
    }

    @PostMapping("/login")
    @Operation(summary = "用户名密码登录")
    public Result<UserVO> login(@Valid @RequestBody UserLoginReq req) {
        return Result.success(userService.login(req));
    }

    @PostMapping("/login/sms")
    @Operation(summary = "手机号验证码登录")
    public Result<UserVO> loginBySms(@Valid @RequestBody SmsLoginReq req) {
        return Result.success(userService.loginBySms(req));
    }

    @PostMapping("/send-code")
    @Operation(summary = "发送验证码")
    public Result<Void> sendCode(@Valid @RequestBody SendCodeReq req) {
        userService.sendCode(req);
        return Result.success();
    }

    @GetMapping("/info")
    @RequireLogin
    @Operation(summary = "获取当前登录用户信息")
    public Result<UserVO> info() {
        return Result.success(userService.info(UserContext.getUserId()));
    }

    @PutMapping("/interest")
    @RequireLogin
    @Operation(summary = "设置兴趣标签")
    public Result<Void> setInterest(@Valid @RequestBody InterestReq req) {
        userService.setInterest(UserContext.getUserId(), req);
        return Result.success();
    }

    @GetMapping("/favorites")
    @RequireLogin
    @Operation(summary = "我的收藏列表")
    public Result<List<FavoriteVO>> favorites() {
        return Result.success(userService.favorites(UserContext.getUserId()));
    }

    @PostMapping("/favorites")
    @RequireLogin
    @Operation(summary = "写入收藏（幂等：已存在则刷新快照）")
    public Result<Void> addFavorite(@Valid @RequestBody FavoriteReq req) {
        userService.addFavorite(UserContext.getUserId(), req);
        return Result.success();
    }

    @DeleteMapping("/favorites/{targetType}/{targetId}")
    @RequireLogin
    @Operation(summary = "取消收藏")
    public Result<Void> removeFavorite(@PathVariable String targetType,
                                       @PathVariable Long targetId) {
        userService.removeFavorite(UserContext.getUserId(), targetType, targetId);
        return Result.success();
    }

    @GetMapping("/footprints")
    @RequireLogin
    @Operation(summary = "我的足迹列表")
    public Result<List<FootprintVO>> footprints() {
        return Result.success(userService.footprints(UserContext.getUserId()));
    }

    @PostMapping("/footprints")
    @RequireLogin
    @Operation(summary = "写入足迹（幂等：已存在则更新访问时间）")
    public Result<Void> addFootprint(@Valid @RequestBody FootprintReq req) {
        userService.addFootprint(UserContext.getUserId(), req);
        return Result.success();
    }

    @DeleteMapping("/footprints")
    @RequireLogin
    @Operation(summary = "清空我的足迹")
    public Result<Void> clearFootprints() {
        userService.clearFootprints(UserContext.getUserId());
        return Result.success();
    }

    @GetMapping("/activities")
    @RequireLogin
    @Operation(summary = "我的报名活动列表")
    public Result<List<SignupVO>> myActivities() {
        return Result.success(userService.mySignups(UserContext.getUserId()));
    }

    @DeleteMapping("/activities/{activityId}")
    @RequireLogin
    @Operation(summary = "取消活动报名")
    public Result<Void> cancelSignup(@PathVariable Long activityId) {
        userService.cancelSignup(UserContext.getUserId(), activityId);
        return Result.success();
    }
}
