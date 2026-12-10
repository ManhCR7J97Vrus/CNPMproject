package com.warehouse.service.impl;

import com.warehouse.dto.request.UserRequest;
import com.warehouse.dto.response.UserResponse;
import com.warehouse.entity.User;
import com.warehouse.entity.enums.Role;
import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import com.warehouse.mapper.UserMapper;
import com.warehouse.repository.UserRepository;
import com.warehouse.service.UserService;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.warehouse.util.WarehouseRules.*;

@Service
@Transactional
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final Clock clock;
    private final AccountActor actor;
    private final StockWriteLock lock;

    @Override
    @Transactional(readOnly = true)
    public UserResponse getProfile() {
        return UserMapper.toResponse(actor.require());
    }

    @Override
    public UserResponse updateProfile(UserRequest.Profile request) {
        lock.acquire();
        User user = actor.require();
        applyContact(user, request.fullName(), request.email(), request.phone(), request.addr());
        return UserMapper.toResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return users.findAll(Sort.by("username")).stream().map(UserMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return UserMapper.toResponse(find(id));
    }

    @Override
    public UserResponse createUser(UserRequest.Create request) {
        lock.acquire();
        String username = text(request.username(), "username");
        if (users.findByUsernameIgnoreCase(username).isPresent()) {
            throw new AppException(ErrorCode.DUPLICATE, "username", "Tên đăng nhập đã dùng");
        }
        require(request.password().getBytes(StandardCharsets.UTF_8).length <= 72,
                "password", "Mật khẩu dài tối đa 72 byte UTF-8");
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwords.encode(request.password()));
        user.setCreatedAt(LocalDateTime.now(clock));
        apply(user, request.fullName(), request.email(), request.phone(), request.addr(), request.role());
        user.setActive(true);
        return UserMapper.toResponse(users.save(user));
    }

    @Override
    public UserResponse updateUser(Long id, UserRequest.Update request) {
        lock.acquire();
        User user = find(id);
        state(!actor.require().getId().equals(id) || (request.active() && request.role() == Role.ADMIN),
                "Không thể tự khóa hoặc hạ quyền tài khoản quản trị đang đăng nhập");
        apply(user, request.fullName(), request.email(), request.phone(), request.addr(), request.role());
        user.setActive(request.active());
        return UserMapper.toResponse(user);
    }

    @Override
    public UserResponse deleteUser(Long id) {
        lock.acquire();
        User requester = actor.require();
        User user = find(id);
        state(!requester.getId().equals(user.getId()), "Không thể xóa tài khoản đang đăng nhập");
        if (user.isActive() && user.getRole() == Role.ADMIN) {
            state(users.countByRoleAndActiveTrue(Role.ADMIN) > 1, "Không thể xóa quản trị viên đang hoạt động cuối cùng");
        }
        user.setActive(false);
        return UserMapper.toResponse(user);
    }

    private void apply(User user, String name, String email, String phone, String address, Role role) {
        applyContact(user, name, email, phone, address);
        user.setRole(role);
    }

    private void applyContact(User user, String name, String email, String phone, String address) {
        user.setFullName(text(name, "fullName"));
        user.setEmail(optional(email));
        user.setPhone(optional(phone));
        user.setAddr(optional(address));
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản"));
    }
}
