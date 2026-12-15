package com.aldo.auth_service.security;

import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.aldo.auth_service.entity.Usuario;
import com.aldo.auth_service.repository.UsuarioRepository;
import com.aldo.auth_service.exception.UsuarioNoEncontradoException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor 
public class CurrentUserService {

    private final UsuarioRepository usuarioRepository;
    
    public Usuario obtenerUsuarioActual(){
        
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if(authentication == null || !authentication.isAuthenticated() || !(authentication.getPrincipal() instanceof UsuarioPrincipal usuarioPrincipal)) {
            throw new InsufficientAuthenticationException("Usuario no autenticado");
        }

        return usuarioRepository.findById(usuarioPrincipal.getId()).orElseThrow(() -> new UsuarioNoEncontradoException());
    }
}