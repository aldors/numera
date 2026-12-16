package com.aldo.auth_service.dtos.auth;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class MeResponse {
    
    private UUID id;
    private String nombre;
    private String email;
    private String estado;
    private String rol;
}
