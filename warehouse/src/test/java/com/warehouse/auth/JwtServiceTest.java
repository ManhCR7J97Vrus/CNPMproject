package com.warehouse.auth;

import static com.warehouse.support.TestData.admin;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.warehouse.config.JwtConfig;
import com.warehouse.entity.User;
import com.warehouse.entity.enums.Role;
import com.warehouse.repository.UserRepository;
import com.warehouse.security.JwtService;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

@DisplayName("Module 1 - Phiên đăng nhập JWT (JwtService)")
class JwtServiceTest {
    static final String SECRET = Base64.getEncoder().encodeToString("khoa-bi-mat-chi-dung-cho-unit-test!!".getBytes());

    final UserRepository users = mock(UserRepository.class);
    JwtService jwt;
    User admin;

    @BeforeEach
    void setUp() {
        admin = admin();
        when(users.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(admin));
        jwt = new JwtService(new JwtConfig(SECRET, 3600), users);
    }

    @Test
    @DisplayName("Token phát ra đọc lại được, có tên đăng nhập, vai trò và hạn 60 phút")
    void issuedTokenCanBeDecoded() {
        Jwt token = jwt.decoder().decode(jwt.issue(admin));

        assertThat(token.getSubject()).isEqualTo("admin");
        assertThat(token.getClaimAsString("role")).isEqualTo("ADMIN");
        assertThat(Duration.between(token.getIssuedAt(), token.getExpiresAt())).isEqualTo(Duration.ofHours(1));
    }

    @Test
    @DisplayName("Token hợp lệ cho tài khoản đang hoạt động thì xác thực với quyền ROLE_ADMIN")
    void authenticatesActiveUser() {
        UsernamePasswordAuthenticationToken auth = jwt.authentication(jwt.decoder().decode(jwt.issue(admin)));

        assertThat(auth.isAuthenticated()).isTrue();
        assertThat(auth.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_ADMIN");
    }

    @Test
    @DisplayName("Tài khoản bị khóa sau khi đăng nhập: token cũ mất hiệu lực ngay")
    void lockedAccountLosesSession() {
        Jwt token = jwt.decoder().decode(jwt.issue(admin));
        admin.setActive(false);

        assertThatThrownBy(() -> jwt.authentication(token)).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("Tài khoản bị đổi vai trò sau khi đăng nhập: token cũ mất hiệu lực ngay")
    void changedRoleLosesSession() {
        Jwt token = jwt.decoder().decode(jwt.issue(admin));
        admin.setRole(Role.MANAGER);

        assertThatThrownBy(() -> jwt.authentication(token)).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("Token ký bằng khóa khác bị từ chối")
    void foreignTokenRejected() {
        String otherSecret = Base64.getEncoder().encodeToString("mot-khoa-hoan-toan-khac-dai-32-byte!".getBytes());
        String foreign = new JwtService(new JwtConfig(otherSecret, 3600), users).issue(admin);

        assertThatThrownBy(() -> jwt.decoder().decode(foreign)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Khóa bí mật ngắn hơn 32 byte thì không cho khởi động")
    void shortSecretRejected() {
        String shortSecret = Base64.getEncoder().encodeToString("ngan".getBytes());

        assertThatThrownBy(() -> new JwtService(new JwtConfig(shortSecret, 3600), users))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
