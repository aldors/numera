package com.aldo.auth_service.mapper;

import org.springframework.stereotype.Component;

import com.aldo.auth_service.dtos.auth.LoginResponse;

@Component
public class LoginMapper {
    
    public static LoginResponse toResponse(String accessToken, String refreshToken){
        return new LoginResponse(accessToken, refreshToken);
    }
}
