package com.aldo.auth_service.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.aldo.auth_service.entity.RefreshToken;
import com.aldo.auth_service.entity.Usuario;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID>{
    
    void deleteByUsuario(Usuario usuario);
    Optional<RefreshToken> findByToken(String refreshToken);
    void deleteByToken(String refreshToken);
}
