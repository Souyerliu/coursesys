package com.example.coursesys.api;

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
import com.example.coursesys.security.LoginUser;
import com.example.coursesys.service.auth.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthSecurityTest {

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private StudentProfileMapper studentProfileMapper;

    private PasswordEncoder passwordEncoder;
    private JwtTokenProvider jwtTokenProvider;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtTokenProvider = new JwtTokenProvider("Test-Secret-Key-For-Unit-Test-Only-2026!", 240);
        authService = new AuthService(sysUserMapper, studentProfileMapper, passwordEncoder, jwtTokenProvider);
    }

    @Test
    void jwtGenerateAndParseShouldPreserveClaimsWithoutDbLookup() {
        JwtTokenProvider.TokenResult tokenResult =
                jwtTokenProvider.generateToken(101L, "20260001", "STUDENT", "测试学生");

        assertThat(tokenResult.token()).isNotBlank();
        assertThat(tokenResult.expiresAt()).isNotNull();

        LoginUser parsed = jwtTokenProvider.parseToken(tokenResult.token());
        assertThat(parsed).isNotNull();
        assertThat(parsed.getUserId()).isEqualTo(101L);
        assertThat(parsed.getUsername()).isEqualTo("20260001");
        assertThat(parsed.getRole()).isEqualTo("STUDENT");
        assertThat(parsed.getDisplayName()).isEqualTo("测试学生");
    }

    @Test
    void jwtParseInvalidTokenShouldReturnNull() {
        assertThat(jwtTokenProvider.parseToken("invalid.jwt.token")).isNull();
    }

    @Test
    void loginSuccessShouldReturnBearerTokenAndUserSummary() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("20260001");
        user.setPasswordHash(passwordEncoder.encode("Student@123"));
        user.setRole("STUDENT");
        user.setDisplayName("学生20260001");
        user.setEnabled(true);

        when(sysUserMapper.selectByUsername("20260001")).thenReturn(user);

        LoginRequest request = new LoginRequest();
        request.setUsername("20260001");
        request.setPassword("Student@123");

        LoginResponse response = authService.login(request);
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getToken()).isNotBlank();
        assertThat(response.getUser().getUsername()).isEqualTo("20260001");
        assertThat(response.getUser().getRole()).isEqualTo("STUDENT");
    }

    @Test
    void loginWithWrongPasswordShouldThrowUnauthorized() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("20260001");
        user.setPasswordHash(passwordEncoder.encode("Student@123"));
        user.setRole("STUDENT");
        user.setDisplayName("学生20260001");
        user.setEnabled(true);

        when(sysUserMapper.selectByUsername("20260001")).thenReturn(user);

        LoginRequest request = new LoginRequest();
        request.setUsername("20260001");
        request.setPassword("WrongPass");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.UNAUTHORIZED.getCode());
    }

    @Test
    void seedSqlBcryptHashesShouldMatchDefaultPasswords() {
        assertThat(passwordEncoder.matches(
                "Student@123",
                "$2a$10$HITqpdVQKWqczeftGyvF9upiEanuOdvMobpGec/0Gyscdwd3EL3n6"
        )).isTrue();
        assertThat(passwordEncoder.matches(
                "Admin@123",
                "$2a$10$MGBG4FbrUifeDvlbBpNUm.a.tXLQnlQBuhE/RYFTb/2j.tlOj73PK"
        )).isTrue();
    }

    @Test
    void getCurrentUserForStudentShouldIncludeStudentProfile() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("20260001");
        user.setRole("STUDENT");
        user.setDisplayName("学生20260001");
        user.setEnabled(true);

        StudentProfile profile = new StudentProfile();
        profile.setId(10L);
        profile.setUserId(1L);
        profile.setStudentNo("20260001");
        profile.setName("学生20260001");
        profile.setGradeYear(2026);
        profile.setCollege("计算机科学与技术学院");
        profile.setMajor("软件工程");

        when(sysUserMapper.selectById(1L)).thenReturn(user);
        when(studentProfileMapper.selectByUserId(1L)).thenReturn(profile);

        CurrentUserResponse me = authService.getCurrentUser(1L);
        assertThat(me.getUsername()).isEqualTo("20260001");
        assertThat(me.getStudentProfile()).isNotNull();
        assertThat(me.getStudentProfile().getStudentNo()).isEqualTo("20260001");
        assertThat(me.getStudentProfile().getGradeYear()).isEqualTo(2026);
    }
}
