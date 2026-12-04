package com.logistics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 认证相关请求对象
 */
public class AuthDto {

    @Data
    public static class LoginRequest {
        @NotBlank(message = "账号不能为空")
        private String username;

        @NotBlank(message = "密码不能为空")
        private String password;
    }

    @Data
    public static class RegisterRequest {
        @NotBlank(message = "账号不能为空")
        @Size(min = 4, max = 32, message = "账号长度需 4-32 位")
        private String username;

        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 32, message = "密码长度需 6-32 位")
        private String password;

        @NotBlank(message = "姓名不能为空")
        private String realName;

        private String phone;
        private String email;
        private String dept;
    }

    @Data
    public static class UpdateProfileRequest {
        private String realName;
        private String phone;
        private String email;
        private String dept;
    }

    @Data
    public static class PasswordRequest {
        @NotBlank(message = "原密码不能为空")
        private String oldPassword;

        @NotBlank(message = "新密码不能为空")
        @Size(min = 6, max = 32, message = "新密码长度需 6-32 位")
        private String newPassword;
    }
}
