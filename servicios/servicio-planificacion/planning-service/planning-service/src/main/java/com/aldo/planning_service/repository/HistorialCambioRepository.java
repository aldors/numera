package com.aldo.planning_service.repository;

import com.aldo.planning_service.entity.HistorialCambio;
import com.aldo.planning_service.enums.TipoEntidadHistorial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface HistorialCambioRepository extends JpaRepository<HistorialCambio, UUID> {

    List<HistorialCambio> findAllByUsuarioIdOrderByFechaCambioDesc(UUID usuarioId);
    List<HistorialCambio> findAllByUsuarioIdAndEntidadAndEntidadIdOrderByFechaCambioDesc(
        UUID usuarioId,
        TipoEntidadHistorial entidad,
        UUID entidadId
    );
}