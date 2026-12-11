package com.aldo.auth_service.dtos.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class MeResponse {
    
    private String nombre;
    private String email;
    private String estado;
    private String rol;
}
