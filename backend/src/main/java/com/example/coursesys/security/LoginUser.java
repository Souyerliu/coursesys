package com.example.coursesys.security;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 轻量认证主体：直接由 JWT Claims 构建，避免 2000 并发请求时每次查库。
 */
@Getter
@AllArgsConstructor
public class LoginUser {
    private final Long userId;
    private final String username;
    private final String role;
    private final String displayName;
}
