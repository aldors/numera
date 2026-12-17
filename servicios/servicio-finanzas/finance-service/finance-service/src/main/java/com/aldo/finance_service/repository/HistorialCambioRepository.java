package com.aldo.finance_service.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.aldo.finance_service.entity.HistorialCambio;
import com.aldo.finance_service.enums.TipoEntidadHistorial;

@Repository
public interface HistorialCambioRepository extends JpaRepository<HistorialCambio, UUID> {
    
    List<HistorialCambio> findAllByUsuarioIdOrderByFechaCambioDesc(
        UUID usuarioId
    );

    List<HistorialCambio> findAllByUsuarioIdAndEntidadAndEntidadIdOrderByFechaCambioDesc(
        UUID usuarioId,
        TipoEntidadHistorial entidad,
        UUID entidadId
    );
}
