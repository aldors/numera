package com.aldo.auth_service.mapper;

import com.aldo.auth_service.dtos.auth.LoginResponse;

public class LoginMapper {
    
    public static LoginResponse toResponse(String accessToken, String refreshToken){
        return new LoginResponse(accessToken, refreshToken);
    }
}
