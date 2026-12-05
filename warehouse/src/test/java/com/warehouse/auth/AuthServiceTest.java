package com.warehouse.auth;

import static com.warehouse.support.TestData.admin;
import static com.warehouse.support.TestData.assertAppError;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.warehouse.config.JwtConfig;
import com.warehouse.dto.request.AuthRequest;
import com.warehouse.dto.response.AuthResponse;
import com.warehouse.entity.User;
import com.warehouse.entity.enums.Role;
import com.warehouse.exception.ErrorCode;
import com.warehouse.repository.UserRepository;
import com.warehouse.security.JwtService;
import com.warehouse.service.impl.AuthServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@DisplayName("Module 1 - Đăng nhập (AuthServiceImpl)")
class AuthServiceTest {
    static final String WRONG = "Tên đăng nhập hoặc mật khẩu không hợp lệ";

    final UserRepository users = mock(UserRepository.class);
    final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(4);
    final JwtConfig config = new JwtConfig(JwtServiceTest.SECRET, 3600);
    AuthServiceImpl service;
    User admin;

    @BeforeEach
    void setUp() {
        admin = admin();
        admin.setPasswordHash(passwords.encode("Test@123"));
        when(users.findByUsernameIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(users.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(admin));
        when(users.findByUsernameIgnoreCase("ADMIN")).thenReturn(Optional.of(admin));
        service = new AuthServiceImpl(users, passwords, new JwtService(config, users), config);
    }

    @Test
    @DisplayName("Đăng nhập đúng: trả token Bearer, vai trò và thời hạn 3600 giây")
    void loginReturnsToken() {
        AuthResponse response = service.login(new AuthRequest.Login("admin", "Test@123"));

        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInSeconds()).isEqualTo(3600);
        assertThat(response.role()).isEqualTo(Role.ADMIN);
        assertThat(response.fullName()).isEqualTo("Nguyễn Văn Quản");
    }

    @Test
    @DisplayName("Tên đăng nhập được bỏ khoảng trắng hai đầu trước khi tìm")
    void usernameIsTrimmed() {
        AuthResponse response = service.login(new AuthRequest.Login("  ADMIN  ", "Test@123"));

        assertThat(response.username()).isEqualTo("admin");
        verify(users).findByUsernameIgnoreCase("ADMIN");
    }

    @Test
    @DisplayName("Sai mật khẩu: báo lỗi chung, không nói rõ sai ở đâu")
    void wrongPassword() {
        assertAppError(() -> service.login(new AuthRequest.Login("admin", "sai_mat_khau")), ErrorCode.UNAUTHORIZED, WRONG);
    }

    @Test
    @DisplayName("Tài khoản không tồn tại: cùng thông báo với sai mật khẩu")
    void unknownUser() {
        assertAppError(() -> service.login(new AuthRequest.Login("khongtontai", "Test@123")), ErrorCode.UNAUTHORIZED, WRONG);
    }

    @Test
    @DisplayName("Tài khoản đã ngừng hoạt động không đăng nhập được")
    void inactiveUser() {
        admin.setActive(false);

        assertAppError(() -> service.login(new AuthRequest.Login("admin", "Test@123")), ErrorCode.UNAUTHORIZED, WRONG);
    }

    @Test
    @DisplayName("Mật khẩu dài quá 72 byte UTF-8 bị từ chối")
    void passwordLongerThan72Bytes() {
        String tooLong = "ă".repeat(37); // 74 byte UTF-8

        assertAppError(() -> service.login(new AuthRequest.Login("admin", tooLong)), ErrorCode.UNAUTHORIZED, WRONG);
    }
}
