package com.aldo.auth_service.security;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class UsuarioPrincipal implements UserDetails {

    private final UUID id;
    private final String email;
    private final String password;
    private final boolean habilitado;
    private final List<GrantedAuthority> autoridades;

    public UsuarioPrincipal(
            UUID id,
            String email,
            String password,
            boolean habilitado,
            List<GrantedAuthority> autoridades
    ) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.habilitado = habilitado;
        this.autoridades = List.copyOf(autoridades);
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return autoridades;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return habilitado;
    }
}

