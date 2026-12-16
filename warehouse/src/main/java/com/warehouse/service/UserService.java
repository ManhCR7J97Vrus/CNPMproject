package com.warehouse.service;

import com.warehouse.dto.request.UserRequest;
import com.warehouse.dto.response.UserResponse;
import java.util.List;

public interface UserService {
    UserResponse getProfile();

    UserResponse updateProfile(UserRequest.Profile request);

    List<UserResponse> listUsers();

    UserResponse getUser(Long id);

    UserResponse createUser(UserRequest.Create request);

    UserResponse updateUser(Long id, UserRequest.Update request);

    UserResponse deleteUser(Long id);
}
