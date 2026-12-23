package com.aldo.finance_service.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.aldo.finance_service.entity.Movimiento;

@Repository
public interface MovimientoRepository extends JpaRepository<Movimiento, UUID> {
    
    @Query("""
        SELECT m FROM Movimiento m
        WHERE (
            m.cuenta.usuarioId = :usuarioId
            OR m.cuentaDestino.usuarioId = :usuarioId
        )
        AND m.fechaEliminacion IS NULL
        ORDER BY m.fechaMovimiento DESC
    """)
    List<Movimiento> buscarActivosPorUsuarioId(@Param("usuarioId") UUID usuarioId);

    @Query("""
        SELECT m FROM Movimiento m
        WHERE m.id = :movimientoId
        AND (
            m.cuenta.usuarioId = :usuarioId
            OR m.cuentaDestino.usuarioId = :usuarioId
        )
        AND m.fechaEliminacion IS NULL
    """)
    Optional<Movimiento> buscarActivoPorIdYUsuarioId(
        @Param("movimientoId") UUID movimientoId,
        @Param("usuarioId") UUID usuarioId
    );

    @Query("""
        SELECT m FROM Movimiento m
        WHERE (
            m.cuenta.id = :cuentaId
            OR m.cuentaDestino.id = :cuentaId
        )
        AND (
            m.cuenta.usuarioId = :usuarioId
            OR m.cuentaDestino.usuarioId = :usuarioId
        )
        AND m.fechaEliminacion IS NULL
        ORDER BY m.fechaMovimiento DESC
    """)
    List<Movimiento> buscarActivosPorCuentaYUsuario(
        @Param("cuentaId") UUID cuentaId,
        @Param("usuarioId") UUID usuarioId
    );

    @Query("""
        SELECT COUNT(m) > 0 FROM Movimiento m
        WHERE m.cuenta.id = :cuentaId
        OR m.cuentaDestino.id = :cuentaId
    """)
    boolean existeMovimientoAsociado(@Param("cuentaId") UUID cuentaId);

    @Query("""
        SELECT m
        FROM Movimiento m
        WHERE m.cuenta.usuarioId = :usuarioId
        AND m.fechaEliminacion IS NULL
        ORDER BY m.fechaMovimiento DESC
    """)
    List<Movimiento> buscarActivosPorUsuario(
        @Param("usuarioId") UUID usuarioId
    );

    @Query("""
        SELECT m
        FROM Movimiento m
        WHERE m.id = :movimientoId
        AND m.cuenta.usuarioId = :usuarioId
        AND m.fechaEliminacion IS NULL
    """)
    Optional<Movimiento> buscarPorIdYUsuario(
        @Param("movimientoId") UUID movimientoId,
        @Param("usuarioId") UUID usuarioId
    );

    @Query("""
        SELECT COUNT(m) > 0
        FROM Movimiento m
        WHERE m.categoria.id = :categoriaId
    """)
    boolean existeMovimientoAsociadoACategoria(@Param("categoriaId") UUID categoriaId);
}
