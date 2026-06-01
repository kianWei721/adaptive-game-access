package com.aga.controller;

import com.aga.common.CommonResult;
import com.aga.dto.UserLoginReq;
import com.aga.dto.UserRegisterReq;
import com.aga.dto.UserUpdateReq;
import com.aga.entity.User;
import com.aga.exception.BusinessException;
import com.aga.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * 用户管理接口
 */
@Tag(name = "用户模块")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public CommonResult<User> register(@Valid @RequestBody UserRegisterReq req) {
        User user = userService.register(
                req.getUsername(), req.getPassword(),
                req.getNickname(), req.getEmail(), req.getDisabilityType()
        );
        return CommonResult.success(user);
    }

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public CommonResult<User> login(@Valid @RequestBody UserLoginReq req) {
        User user = userService.login(req.getUsername(), req.getPassword());
        return CommonResult.success(user);
    }

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/current")
    public CommonResult<User> current(@RequestParam Long userId) {
        User user = userService.getById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setPassword(null);
        return CommonResult.success(user);
    }

    @Operation(summary = "更新用户基本信息")
    @PutMapping("/profile-basic")
    public CommonResult<Void> updateProfile(@Valid @RequestBody UserUpdateReq req) {
        User user = userService.getById(req.getUserId());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (req.getNickname() != null) user.setNickname(req.getNickname());
        if (req.getEmail() != null) user.setEmail(req.getEmail());
        if (req.getDisabilityType() != null) user.setDisabilityType(req.getDisabilityType());
        user.setUpdateTime(LocalDateTime.now());
        userService.updateById(user);
        return CommonResult.success();
    }
}
