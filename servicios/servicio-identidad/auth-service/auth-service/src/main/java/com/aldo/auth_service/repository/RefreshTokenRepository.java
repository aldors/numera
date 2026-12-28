package com.aldo.auth_service.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.aldo.auth_service.entity.RefreshToken;
import com.aldo.auth_service.entity.Usuario;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID>{
    
    Optional<RefreshToken> findByTokenHash(String refreshToken);
    List<RefreshToken> findAllByUsuarioAndFechaRevocacionIsNull(Usuario usuario);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        DELETE FROM RefreshToken rt
        WHERE (rt.fechaRevocacion IS NOT NULL AND rt.fechaRevocacion < :corte)
           OR rt.fechaExpiracion < :corte
        """)
    int eliminarRevocadosYExpirados(@Param("corte") Instant corte);
}
