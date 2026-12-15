package com.aldo.auth_service.security;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.aldo.auth_service.entity.Usuario;
import com.aldo.auth_service.enums.EstadoUsuario;
import com.aldo.auth_service.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
public class CustomUserDetailsService implements  UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    @Override
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        
		Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado con este email"));

        return new UsuarioPrincipal(
            usuario.getId(),
            usuario.getEmail(),
            usuario.getPassword(),
            usuario.getEstado() == EstadoUsuario.ACTIVO,
            List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name()))
        );
	}

    public UsuarioPrincipal loadById(UUID id) {

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Usuario no encontrado")
                );

        return new UsuarioPrincipal(
                usuario.getId(),
                usuario.getEmail(),
                usuario.getPassword(),
                usuario.getEstado() == EstadoUsuario.ACTIVO,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name()))
        );
    }
    
}
