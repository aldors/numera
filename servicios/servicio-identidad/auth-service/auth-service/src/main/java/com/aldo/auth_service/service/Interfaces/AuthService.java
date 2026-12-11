package com.aldo.auth_service.service.Interfaces;

import com.aldo.auth_service.dtos.auth.LoginRequest;
import com.aldo.auth_service.dtos.auth.LoginResponse;
import com.aldo.auth_service.dtos.auth.LogoutRequest;
import com.aldo.auth_service.dtos.auth.MeResponse;
import com.aldo.auth_service.dtos.auth.RefreshTokenRequest;
import com.aldo.auth_service.dtos.auth.RegistroRequest;
import com.aldo.auth_service.dtos.auth.RegistroResponse;

public interface AuthService {
    public RegistroResponse registro(RegistroRequest registroRequest);
    public LoginResponse login(LoginRequest loginRequest);
    public LoginResponse refreshToken(RefreshTokenRequest refreshTokenRequest);
    public String logout(LogoutRequest logoutRequest);
    public MeResponse me();
}
