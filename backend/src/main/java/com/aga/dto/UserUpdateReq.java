package com.aga.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 用户基本信息更新请求
 */
@Data
public class UserUpdateReq {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    private String nickname;

    @Email(message = "邮箱格式不正确")
    private String email;

    private String disabilityType;
}
