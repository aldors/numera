package com.aldo.finance_service.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.aldo.finance_service.entity.Categoria;
import com.aldo.finance_service.enums.TipoCategoria;

@Repository
public interface CategoriaRepository extends JpaRepository<Categoria, UUID>{
    
    @Query("""
        SELECT c FROM Categoria c
        WHERE c.tipo = :tipo
        AND (
            c.predeterminada = true
            OR c.usuarioId = :usuarioId
        )
        ORDER BY c.nombre ASC
    """)
    List<Categoria> buscarDisponiblesPorUsuarioYTipo(
        @Param("usuarioId") UUID usuarioId,
        @Param("tipo") TipoCategoria tipo
    );

    @Query("""
        SELECT c FROM Categoria c
        WHERE c.id = :categoriaId
        AND c.tipo = :tipo
        AND (
            c.predeterminada = true
            OR c.usuarioId = :usuarioId
        )
    """)
    Optional<Categoria> buscarDisponiblePorIdUsuarioYTipo(
        @Param("categoriaId") UUID categoriaId,
        @Param("usuarioId") UUID usuarioId,
        @Param("tipo") TipoCategoria tipo
    );

    @Query("""
        SELECT c
        FROM Categoria c
        WHERE c.id = :categoriaId
        AND c.tipo = :tipo
        AND (
            (c.predeterminada = true AND c.usuarioId IS NULL)
            OR c.usuarioId = :usuarioId
        )
    """)
    Optional<Categoria> buscarCategoriaDisponible(
        @Param("categoriaId") UUID categoriaId,
        @Param("usuarioId") UUID usuarioId,
        @Param("tipo") TipoCategoria tipo
    );
}
