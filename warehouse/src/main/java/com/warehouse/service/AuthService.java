package com.warehouse.service;

import com.warehouse.dto.request.AuthRequest;
import com.warehouse.dto.response.AuthResponse;

public interface AuthService {
    AuthResponse login(AuthRequest.Login request);
}
