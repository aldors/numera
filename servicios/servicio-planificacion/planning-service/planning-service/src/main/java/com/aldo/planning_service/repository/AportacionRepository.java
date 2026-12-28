package com.aldo.planning_service.repository;

import com.aldo.planning_service.entity.Aportacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AportacionRepository extends JpaRepository<Aportacion, UUID> {

    List<Aportacion> findAllByMetaIdAndFechaEliminacionIsNullOrderByFechaAportacionDesc(UUID metaId);
    Optional<Aportacion> findByIdAndMetaIdAndFechaEliminacionIsNull(UUID id, UUID metaId);

    @Query("""
        SELECT COALESCE(SUM(a.monto), 0)
        FROM Aportacion a
        WHERE a.meta.id = :metaId
        AND a.fechaEliminacion IS NULL
    """)
    BigDecimal calcularTotalAportado(@Param("metaId") UUID metaId);
    boolean existsByMetaIdAndFechaEliminacionIsNull(UUID metaId);
}
