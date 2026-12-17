package com.aldo.finance_service.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.aldo.finance_service.entity.Cuenta;

@Repository
public interface CuentaRepository extends JpaRepository<Cuenta, UUID>{
    
    List<Cuenta> findAllByUsuarioIdAndFechaEliminacionIsNull(UUID usuarioId);
    Optional<Cuenta> findByIdAndUsuarioIdAndFechaEliminacionIsNull(UUID id, UUID usuarioId);
}
