package com.aldo.finance_service.service.implementaciones;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aldo.finance_service.dto.categoria.ActualizarCategoriaRequest;
import com.aldo.finance_service.dto.categoria.CategoriaResponse;
import com.aldo.finance_service.dto.categoria.CategoriaRequest;
import com.aldo.finance_service.entity.Categoria;
import com.aldo.finance_service.enums.TipoEntidadHistorial;
import com.aldo.finance_service.enums.TipoOperacionHistorial;
import com.aldo.finance_service.exception.CategoriaConMovimientosException;
import com.aldo.finance_service.exception.CategoriaNombreDuplicadoException;
import com.aldo.finance_service.exception.CategoriaNoEncontradaException;
import com.aldo.finance_service.exception.CategoriaPredeterminadaException;
import com.aldo.finance_service.mapper.CategoriaMapper;
import com.aldo.finance_service.repository.CategoriaRepository;
import com.aldo.finance_service.repository.MovimientoRepository;
import com.aldo.finance_service.security.CurrentUserService;
import com.aldo.finance_service.service.interfaces.CategoriaService;
import com.aldo.finance_service.service.interfaces.HistorialCambioService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class CategoriaServiceImpl implements CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final MovimientoRepository movimientoRepository;
    private final CategoriaMapper categoriaMapper;
    private final CurrentUserService currentUserService;
    private final HistorialCambioService historialCambioService;

    @Override
    public CategoriaResponse crear(CategoriaRequest request) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        String nombre = request.getNombre().trim();

        if (categoriaRepository.existeCategoriaConNombre(nombre, request.getTipo(), usuarioId)) {
            throw new CategoriaNombreDuplicadoException();
        }

        Categoria categoria = Categoria.builder()
            .usuarioId(usuarioId)
            .nombre(nombre)
            .tipo(request.getTipo())
            .predeterminada(false)
            .build();

        categoria = categoriaRepository.save(categoria);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.CATEGORIA,
            categoria.getId(),
            TipoOperacionHistorial.CREACION,
            null,
            obtenerDatos(categoria)
        );

        return categoriaMapper.toResponse(categoria);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {

        UUID usuarioId = currentUserService.obtenerUsuarioId();
        List<Categoria> categorias = categoriaRepository.buscarTodasDisponiblesPorUsuario(usuarioId);

        return categoriaMapper.toResponseList(categorias);
    }

    @Override
    @Transactional(readOnly = true)
    public CategoriaResponse obtenerPorId(UUID categoriaId) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();
        Categoria categoria = obtenerCategoriaDisponible(categoriaId, usuarioId);

        return categoriaMapper.toResponse(categoria);
    }

    @Override
    public CategoriaResponse actualizar(UUID categoriaId, ActualizarCategoriaRequest request) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        Categoria categoria = obtenerCategoriaDisponible(categoriaId, usuarioId);

        validarCategoriaPersonalizada(categoria);

        String nombre = request.getNombre().trim();

        if (categoriaRepository.existeOtraCategoriaConNombre(categoriaId, nombre, categoria.getTipo(), usuarioId)) {
            throw new CategoriaNombreDuplicadoException();
        }

        Map<String, Object> datosAnteriores = obtenerDatos(categoria);

        categoria.setNombre(nombre);

        categoria = categoriaRepository.save(categoria);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.CATEGORIA,
            categoria.getId(),
            TipoOperacionHistorial.EDICION,
            datosAnteriores,
            obtenerDatos(categoria)
        );

        return categoriaMapper.toResponse(categoria);
    }

    @Override
    public void eliminar(UUID categoriaId) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        Categoria categoria = obtenerCategoriaDisponible(categoriaId, usuarioId);

        validarCategoriaPersonalizada(categoria);

        if (movimientoRepository.existeMovimientoAsociadoACategoria(categoriaId)) {
            throw new CategoriaConMovimientosException();
        }

        Map<String, Object> datosAnteriores = obtenerDatos(categoria);

        categoriaRepository.delete(categoria);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.CATEGORIA,
            categoriaId,
            TipoOperacionHistorial.ELIMINACION,
            datosAnteriores,
            null
        );
    }


    private Categoria obtenerCategoriaDisponible(UUID categoriaId, UUID usuarioId) {

        return categoriaRepository.buscarDisponiblePorIdYUsuario(categoriaId, usuarioId)
            .orElseThrow(CategoriaNoEncontradaException::new);
    }

    private void validarCategoriaPersonalizada(Categoria categoria) {

        if (categoria.isPredeterminada() || categoria.getUsuarioId() == null) {
            throw new CategoriaPredeterminadaException();
        }
    }

    private Map<String, Object> obtenerDatos(Categoria categoria) {

        Map<String, Object> datos = new LinkedHashMap<>();

        datos.put("id", categoria.getId());
        datos.put("nombre", categoria.getNombre());
        datos.put("tipo", categoria.getTipo());
        datos.put("predeterminada", categoria.isPredeterminada());

        return datos;
    }
}
