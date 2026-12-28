package com.aldo.planning_service.repository;

import com.aldo.planning_service.entity.MetaFinanciera;
import com.aldo.planning_service.enums.EstadoMetaFinanciera;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MetaFinancieraRepository extends JpaRepository<MetaFinanciera, UUID> {

    List<MetaFinanciera> findAllByUsuarioIdAndFechaEliminacionIsNull(UUID usuarioId);
    List<MetaFinanciera> findAllByUsuarioIdAndEstadoAndFechaEliminacionIsNull(UUID usuarioId, EstadoMetaFinanciera estado);
    Optional<MetaFinanciera> findByIdAndUsuarioIdAndFechaEliminacionIsNull(UUID id, UUID usuarioId);
}