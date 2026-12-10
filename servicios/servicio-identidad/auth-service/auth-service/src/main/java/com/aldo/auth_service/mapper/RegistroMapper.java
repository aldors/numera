package com.aldo.auth_service.mapper;

import org.springframework.stereotype.Component;

import com.aldo.auth_service.dtos.auth.RegistroRequest;
import com.aldo.auth_service.dtos.auth.RegistroResponse;
import com.aldo.auth_service.entity.Usuario;
import com.aldo.auth_service.enums.Role;

@Component
public class RegistroMapper {
    
    public static Usuario toEntity(RegistroRequest registroRequest){

        return Usuario.builder()
            .nombre(registroRequest.getNombre())
            .apellido(registroRequest.getApellido())
            .email(registroRequest.getEmail())
            .password(registroRequest.getPassword())
            .rol(Role.USER)
            .build();
    }

    public static RegistroResponse toResponse(Usuario usuario){

        return new RegistroResponse(
            usuario.getNombre(),
            usuario.getApellido(),
            usuario.getEmail(),
            usuario.getRol().name()
        );
    }
}
