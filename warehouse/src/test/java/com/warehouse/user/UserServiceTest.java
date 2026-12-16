package com.warehouse.user;

import static com.warehouse.support.TestData.admin;
import static com.warehouse.support.TestData.assertAppError;
import static com.warehouse.support.TestData.assertFieldError;
import static com.warehouse.support.TestData.staff;
import static com.warehouse.support.TestData.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.warehouse.dto.request.UserRequest;
import com.warehouse.dto.response.UserResponse;
import com.warehouse.entity.User;
import com.warehouse.entity.enums.Role;
import com.warehouse.exception.ErrorCode;
import com.warehouse.service.impl.ServiceFixtures;
import com.warehouse.service.impl.ServiceFixtures.Repos;
import com.warehouse.service.impl.UserServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@DisplayName("Module 2 - Quản lý tài khoản (UserServiceImpl)")
class UserServiceTest {
    static final String SELF_LOCK = "Không thể tự khóa hoặc hạ quyền tài khoản quản trị đang đăng nhập";

    final Repos repos = new Repos();
    final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(4);
    UserServiceImpl service;
    User admin;
    User staff;

    @BeforeEach
    void setUp() {
        admin = admin();
        staff = staff();
        ServiceFixtures.signIn(repos, admin);
        ServiceFixtures.knows(repos, staff);
        service = ServiceFixtures.userService(repos, passwords);
    }

    @AfterEach
    void tearDown() {
        ServiceFixtures.signOut();
    }

    @Test
    void profileIsResolvedFromSignedInUser() {
        ServiceFixtures.signIn(repos, staff);
        UserResponse profile = service.getProfile();
        assertThat(profile.id()).isEqualTo(staff.getId());
        assertThat(profile.username()).isEqualTo(staff.getUsername());
    }

    @Test
    void editOwnContactKeepsIdentityAndPermissions() {
        ServiceFixtures.signIn(repos, staff);
        String passwordHash = staff.getPasswordHash();
        String username = staff.getUsername();
        String adminName = admin.getFullName();
        UserResponse profile = service.updateProfile(new UserRequest.Profile(
                "  Phạm Anh Tuấn  ", "tuan@example.com", " 0900000999 ", "  Hà Nội  "));
        assertThat(profile.fullName()).isEqualTo("Phạm Anh Tuấn");
        assertThat(profile.phone()).isEqualTo("0900000999");
        assertThat(profile.addr()).isEqualTo("Hà Nội");
        assertThat(profile.role()).isEqualTo(Role.STAFF);
        assertThat(profile.active()).isTrue();
        assertThat(staff.getUsername()).isEqualTo(username);
        assertThat(staff.getPasswordHash()).isEqualTo(passwordHash);
        assertThat(admin.getFullName()).isEqualTo(adminName);
    }

    @Test
    void blankProfileNameIsRejected() {
        assertFieldError(() -> service.updateProfile(new UserRequest.Profile("  ", null, null, null)), "fullName");
    }

    @Test
    void inactiveAccountCannotEditProfile() {
        staff.setActive(false);
        ServiceFixtures.signIn(repos, staff);
        assertAppError(() -> service.updateProfile(new UserRequest.Profile("Tuấn", null, null, null)),
                ErrorCode.UNAUTHORIZED, "Cần xác thực");
    }

    private static UserRequest.Create create(String username, String password, String fullName) {
        return new UserRequest.Create(username, password, fullName, "moi01@kho.vn", null, null, Role.STAFF);
    }

    @Test
    @DisplayName("Thêm tài khoản: bỏ khoảng trắng, mã hóa mật khẩu, mặc định đang hoạt động")
    void createUser() {
        UserResponse created = service.createUser(create(" nv_moi01 ", "Kho@2026", " Nguyễn Văn Mới "));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(repos.users).save(saved.capture());
        assertThat(created.username()).isEqualTo("nv_moi01");
        assertThat(created.fullName()).isEqualTo("Nguyễn Văn Mới");
        assertThat(created.active()).isTrue();
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("Kho@2026");
        assertThat(passwords.matches("Kho@2026", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    @DisplayName("Tên đăng nhập trùng (khác chữ hoa thường) bị từ chối")
    void duplicateUsername() {
        assertAppError(() -> service.createUser(create("Admin", "Kho@2026", "Ai đó")),
                ErrorCode.DUPLICATE, "Tên đăng nhập đã dùng");
        verify(repos.users, never()).save(any());
    }

    @Test
    @DisplayName("Họ tên chỉ có khoảng trắng bị báo lỗi tại trường fullName")
    void blankFullName() {
        assertFieldError(() -> service.createUser(create("nv_moi02", "Kho@2026", "   ")), "fullName");
    }

    @Test
    @DisplayName("Mật khẩu dài quá 72 byte bị báo lỗi tại trường password")
    void passwordTooLong() {
        assertFieldError(() -> service.createUser(create("nv_moi02", "ê".repeat(40), "Nguyễn Văn Mới")), "password");
    }

    @Test
    @DisplayName("Sửa tài khoản khác: đổi họ tên, vai trò và khóa tài khoản")
    void updateOtherUser() {
        UserResponse updated = service.updateUser(staff.getId(), new UserRequest.Update(
                "Phạm Anh Tuấn (sửa)", null, null, null, Role.MANAGER, false));

        assertThat(updated.fullName()).isEqualTo("Phạm Anh Tuấn (sửa)");
        assertThat(updated.role()).isEqualTo(Role.MANAGER);
        assertThat(updated.active()).isFalse();
    }

    @Test
    @DisplayName("Admin không được tự hạ quyền của chính mình")
    void cannotDemoteSelf() {
        assertAppError(() -> service.updateUser(admin.getId(), new UserRequest.Update(
                admin.getFullName(), null, null, null, Role.MANAGER, true)), ErrorCode.INVALID_STATE, SELF_LOCK);
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    @DisplayName("Admin không được tự khóa tài khoản của chính mình")
    void cannotLockSelf() {
        assertAppError(() -> service.updateUser(admin.getId(), new UserRequest.Update(
                admin.getFullName(), null, null, null, Role.ADMIN, false)), ErrorCode.INVALID_STATE, SELF_LOCK);
        assertThat(admin.isActive()).isTrue();
    }

    @Test
    @DisplayName("Xóa tài khoản là vô hiệu hóa, không xóa khỏi cơ sở dữ liệu")
    void deleteDeactivates() {
        UserResponse deleted = service.deleteUser(staff.getId());

        assertThat(deleted.active()).isFalse();
        verify(repos.users, never()).delete(any());
        verify(repos.users, never()).deleteById(any());
    }

    @Test
    @DisplayName("Không được xóa tài khoản đang đăng nhập")
    void cannotDeleteSelf() {
        assertAppError(() -> service.deleteUser(admin.getId()),
                ErrorCode.INVALID_STATE, "Không thể xóa tài khoản đang đăng nhập");
    }

    @Test
    @DisplayName("Không được xóa quản trị viên đang hoạt động cuối cùng")
    void cannotDeleteLastActiveAdmin() {
        User otherAdmin = user(15, "admin2", "Quản trị 2", Role.ADMIN);
        ServiceFixtures.knows(repos, otherAdmin);
        when(repos.users.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(1L);

        assertAppError(() -> service.deleteUser(otherAdmin.getId()),
                ErrorCode.INVALID_STATE, "Không thể xóa quản trị viên đang hoạt động cuối cùng");
        assertThat(otherAdmin.isActive()).isTrue();
    }
}
