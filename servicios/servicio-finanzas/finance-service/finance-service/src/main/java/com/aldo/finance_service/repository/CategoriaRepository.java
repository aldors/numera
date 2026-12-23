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
    
    // Listar categorías disponibles por tipo.
    @Query("""
        SELECT c FROM Categoria c
        WHERE c.tipo = :tipo
        AND (
            (c.predeterminada = true AND c.usuarioId IS NULL)
            OR (c.predeterminada = false AND c.usuarioId = :usuarioId)
        )
        ORDER BY c.nombre ASC
    """)
    List<Categoria> buscarDisponiblesPorUsuarioYTipo(
        @Param("usuarioId") UUID usuarioId,
        @Param("tipo") TipoCategoria tipo
    );

    // Buscar una categoría disponible por ID y tipo.
    @Query("""
        SELECT c FROM Categoria c
        WHERE c.id = :categoriaId
        AND c.tipo = :tipo
        AND (
            (c.predeterminada = true AND c.usuarioId IS NULL)
            OR (c.predeterminada = false AND c.usuarioId = :usuarioId)
        )
    """)
    Optional<Categoria> buscarDisponiblePorIdUsuarioYTipo(
        @Param("categoriaId") UUID categoriaId,
        @Param("usuarioId") UUID usuarioId,
        @Param("tipo") TipoCategoria tipo
    );

    // Buscar una categoría disponible por ID.
    @Query("""
        SELECT c FROM Categoria c
        WHERE c.id = :categoriaId
        AND (
            (c.predeterminada = true AND c.usuarioId IS NULL)
            OR (c.predeterminada = false AND c.usuarioId = :usuarioId)
        )
    """)
    Optional<Categoria> buscarDisponiblePorIdYUsuario(
        @Param("categoriaId") UUID categoriaId,
        @Param("usuarioId") UUID usuarioId
    );

    // Listar todas las categorías disponibles para un usuario.
    @Query("""
        SELECT c FROM Categoria c
        WHERE (
            (c.predeterminada = true AND c.usuarioId IS NULL)
            OR (c.predeterminada = false AND c.usuarioId = :usuarioId)
        )
        ORDER BY c.tipo ASC, c.nombre ASC
    """)
    List<Categoria> buscarTodasDisponiblesPorUsuario(
        @Param("usuarioId") UUID usuarioId
    );

    // Comprobar si existe una categoría disponible con el mismo nombre y tipo.
    @Query("""
        SELECT COUNT(c) > 0 FROM Categoria c
        WHERE c.tipo = :tipo
        AND LOWER(c.nombre) = LOWER(:nombre)
        AND (
            (c.predeterminada = true AND c.usuarioId IS NULL)
            OR (c.predeterminada = false AND c.usuarioId = :usuarioId)
        )
    """)
    boolean existeCategoriaConNombre(
        @Param("nombre") String nombre,
        @Param("tipo") TipoCategoria tipo,
        @Param("usuarioId") UUID usuarioId
    );

    // Consulta utilizada por MovimientoServiceImpl.
    @Query("""
        SELECT c
        FROM Categoria c
        WHERE c.id = :categoriaId
        AND c.tipo = :tipo
        AND (
            (c.predeterminada = true AND c.usuarioId IS NULL)
            OR (c.predeterminada = false AND c.usuarioId = :usuarioId)
        )
    """)
    Optional<Categoria> buscarCategoriaDisponible(
        @Param("categoriaId") UUID categoriaId,
        @Param("usuarioId") UUID usuarioId,
        @Param("tipo") TipoCategoria tipo
    );

    @Query("""
        SELECT COUNT(c) > 0 FROM Categoria c
        WHERE c.id <> :categoriaId
        AND c.tipo = :tipo
        AND LOWER(c.nombre) = LOWER(:nombre)
        AND (
            (c.predeterminada = true AND c.usuarioId IS NULL)
            OR (c.predeterminada = false AND c.usuarioId = :usuarioId)
        )
    """)
    boolean existeOtraCategoriaConNombre(
        @Param("categoriaId") UUID categoriaId,
        @Param("nombre") String nombre,
        @Param("tipo") TipoCategoria tipo,
        @Param("usuarioId") UUID usuarioId
    );
}
