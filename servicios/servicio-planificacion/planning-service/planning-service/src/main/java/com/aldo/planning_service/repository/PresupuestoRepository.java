package com.aldo.planning_service.repository;

import com.aldo.planning_service.entity.Presupuesto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PresupuestoRepository extends JpaRepository<Presupuesto, UUID> {

    List<Presupuesto> findAllByUsuarioIdAndFechaEliminacionIsNull(UUID usuarioId);
    Optional<Presupuesto> findByIdAndUsuarioIdAndFechaEliminacionIsNull( UUID id, UUID usuarioId);

    boolean existsByUsuarioIdAndCategoriaIdAndFechaInicioAndFechaFinAndFechaEliminacionIsNull(
            UUID usuarioId, UUID categoriaId, 
            LocalDate fechaInicio, LocalDate fechaFin);

    @Query("""
        SELECT COUNT(p) > 0
        FROM Presupuesto p
        WHERE p.usuarioId = :usuarioId
        AND p.categoriaId = :categoriaId
        AND p.fechaEliminacion IS NULL
        AND p.fechaInicio <= :fechaFin
        AND p.fechaFin >= :fechaInicio
        AND (:presupuestoId IS NULL OR p.id <> :presupuestoId)
    """)
    boolean existePresupuestoSuperpuesto(
            @Param("usuarioId") UUID usuarioId,
            @Param("categoriaId") UUID categoriaId,
            @Param("fechaInicio") LocalDate fechaInicio,
            @Param("fechaFin") LocalDate fechaFin,
            @Param("presupuestoId") UUID presupuestoId);
}