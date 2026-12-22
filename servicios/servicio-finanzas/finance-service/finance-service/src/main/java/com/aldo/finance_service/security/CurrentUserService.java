package com.aldo.finance_service.security;

import java.util.UUID;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {
    
    public UUID obtenerUsuarioId() {
 
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        
        if (autenticacion == null || !autenticacion.isAuthenticated() || autenticacion instanceof AnonymousAuthenticationToken || autenticacion.getPrincipal() == null) {
            throw new InsufficientAuthenticationException("Usuario no autenticado");
        }

        try {
            return UUID.fromString(autenticacion.getName());
        } catch (IllegalArgumentException ex) {
            throw new InsufficientAuthenticationException("La identidad autenticada no contiene un UUID válido");
        }
    }
}
