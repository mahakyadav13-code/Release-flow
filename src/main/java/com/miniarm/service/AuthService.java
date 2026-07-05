package com.miniarm.service;

import com.miniarm.dto.request.LoginRequest;
import com.miniarm.dto.request.RefreshTokenRequest;
import com.miniarm.dto.request.RegisterRequest;
import com.miniarm.dto.response.AuthResponse;

/** Authentication operations: register a tenant + admin, login, refresh. */
public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshTokenRequest request);
}
