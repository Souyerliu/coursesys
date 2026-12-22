package com.example.coursesys.service.auth;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.dto.request.LoginRequest;
import com.example.coursesys.dto.response.CurrentUserResponse;
import com.example.coursesys.dto.response.LoginResponse;
import com.example.coursesys.entity.StudentProfile;
import com.example.coursesys.entity.SysUser;
import com.example.coursesys.mapper.StudentProfileMapper;
import com.example.coursesys.mapper.SysUserMapper;
import com.example.coursesys.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public LoginResponse login(LoginRequest request) {
        SysUser user = sysUserMapper.selectByUsername(request.getUsername().trim());
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号不存在、已禁用或密码错误");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号不存在、已禁用或密码错误");
        }

        JwtTokenProvider.TokenResult tokenResult = jwtTokenProvider.generateToken(
                user.getId(), user.getUsername(), user.getRole(), user.getDisplayName());

        return LoginResponse.builder()
                .token(tokenResult.token())
                .tokenType("Bearer")
                .expiresAt(tokenResult.expiresAt())
                .user(LoginResponse.UserSummary.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .role(user.getRole())
                        .displayName(user.getDisplayName())
                        .build())
                .build();
    }

    public CurrentUserResponse getCurrentUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "当前账号不可用，请重新登录");
        }

        CurrentUserResponse.StudentProfileInfo profileInfo = null;
        if ("STUDENT".equals(user.getRole())) {
            StudentProfile profile = studentProfileMapper.selectByUserId(user.getId());
            if (profile != null) {
                profileInfo = CurrentUserResponse.StudentProfileInfo.builder()
                        .studentNo(profile.getStudentNo())
                        .gradeYear(profile.getGradeYear())
                        .college(profile.getCollege())
                        .major(profile.getMajor())
                        .build();
            }
        }

        return CurrentUserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .displayName(user.getDisplayName())
                .studentProfile(profileInfo)
                .build();
    }
}
