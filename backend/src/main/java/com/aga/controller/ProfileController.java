package com.aga.controller;

import com.aga.common.CommonResult;
import com.aga.entity.UserProfile;
import com.aga.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 用户能力画像接口
 */
@Tag(name = "画像模块")
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserProfileService userProfileService;

    @Operation(summary = "生成/更新用户画像")
    @PostMapping("/generate/{userId}")
    public CommonResult<UserProfile> generate(@PathVariable Long userId) {
        return CommonResult.success(userProfileService.generateProfile(userId));
    }

    @Operation(summary = "获取当前用户画像")
    @GetMapping("/current")
    public CommonResult<UserProfile> current(@RequestParam Long userId) {
        return CommonResult.success(userProfileService.getLatestByUserId(userId));
    }

    @Operation(summary = "根据用户ID获取画像")
    @GetMapping("/{userId}")
    public CommonResult<UserProfile> getByUserId(@PathVariable Long userId) {
        return CommonResult.success(userProfileService.getLatestByUserId(userId));
    }
}
