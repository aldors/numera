package com.aldo.auth_service.dtos.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class RegistroResponse {
    
    private String nombre;
    private String apellido;
    private String email;
    private String rol;
}
