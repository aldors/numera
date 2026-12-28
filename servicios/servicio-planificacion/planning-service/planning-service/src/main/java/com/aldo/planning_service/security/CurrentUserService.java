package com.aldo.planning_service.security;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {
    
    public UUID obtenerUsuarioId() {

        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();

        if (autenticacion == null || !autenticacion.isAuthenticated() || autenticacion.getPrincipal() == null|| "anonymousUser".equals(autenticacion.getPrincipal())) {
            throw new IllegalStateException("Usuario no autenticado");
        }

        try {
            return UUID.fromString(autenticacion.getPrincipal().toString());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Identificador de usuario inválido");
        }
    }
}
