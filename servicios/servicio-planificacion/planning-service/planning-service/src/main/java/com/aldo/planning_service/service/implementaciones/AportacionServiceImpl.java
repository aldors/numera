package com.aldo.planning_service.service.implementaciones;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aldo.planning_service.dto.aportacion.ActualizarAportacionRequest;
import com.aldo.planning_service.dto.aportacion.AportacionRequest;
import com.aldo.planning_service.dto.aportacion.AportacionResponse;
import com.aldo.planning_service.entity.Aportacion;
import com.aldo.planning_service.entity.MetaFinanciera;
import com.aldo.planning_service.enums.EstadoMetaFinanciera;
import com.aldo.planning_service.enums.TipoEntidadHistorial;
import com.aldo.planning_service.enums.TipoOperacionHistorial;
import com.aldo.planning_service.exception.AportacionNoEncontradaException;
import com.aldo.planning_service.exception.AportacionSuperaObjetivoException;
import com.aldo.planning_service.exception.MetaEstadoInvalidoException;
import com.aldo.planning_service.exception.MetaNoEncontradaException;
import com.aldo.planning_service.mapper.AportacionMapper;
import com.aldo.planning_service.repository.AportacionRepository;
import com.aldo.planning_service.repository.MetaFinancieraRepository;
import com.aldo.planning_service.security.CurrentUserService;
import com.aldo.planning_service.service.interfaces.AportacionService;
import com.aldo.planning_service.service.interfaces.HistorialCambioService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class AportacionServiceImpl implements AportacionService {

    private final AportacionRepository aportacionRepository;
    private final MetaFinancieraRepository metaRepository;
    private final AportacionMapper aportacionMapper;
    private final CurrentUserService currentUserService;
    private final HistorialCambioService historialCambioService;

    @Override
    public AportacionResponse crear(UUID metaId, AportacionRequest request) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        MetaFinanciera meta = buscarMeta(metaId, usuarioId);

        validarMetaActiva(meta);

        BigDecimal totalActual = aportacionRepository.calcularTotalAportado(metaId);

        validarMontoDisponible(totalActual, request.getMonto(), meta.getMontoObjetivo());

        String descripcion = normalizarDescripcion(request.getDescripcion());
        Aportacion aportacion = aportacionMapper.toEntity(request, meta, descripcion);

        Aportacion aportacionGuardada = aportacionRepository.save(aportacion);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.APORTACION,
            aportacionGuardada.getId(),
            TipoOperacionHistorial.CREACION,
            null,
            obtenerDatosAportacion(aportacionGuardada)
        );

        actualizarEstadoMeta(meta);

        return aportacionMapper.toResponse(aportacionGuardada);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AportacionResponse> listar(UUID metaId) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        buscarMeta(metaId, usuarioId);

        return aportacionRepository.findAllByMetaIdAndFechaEliminacionIsNullOrderByFechaAportacionDesc(metaId)
                .stream()
                .map(aportacionMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AportacionResponse buscarPorId(UUID metaId, UUID aportacionId) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        buscarMeta(metaId, usuarioId);

        Aportacion aportacion = buscarAportacion(aportacionId, metaId);

        return aportacionMapper.toResponse(aportacion);
    }

    @Override
    public AportacionResponse actualizar(UUID metaId, UUID aportacionId, ActualizarAportacionRequest request) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        MetaFinanciera meta = buscarMeta(metaId, usuarioId);

        validarMetaNoCancelada(meta);

        Aportacion aportacion = buscarAportacion(aportacionId, metaId);

        BigDecimal totalActual = aportacionRepository.calcularTotalAportado(metaId);

        BigDecimal totalSinAportacionActual = totalActual.subtract(aportacion.getMonto());

        validarMontoDisponible(totalSinAportacionActual, request.getMonto(), meta.getMontoObjetivo());

        Map<String, Object> datosAnteriores = obtenerDatosAportacion(aportacion);

        aportacion.setMonto(request.getMonto());
        aportacion.setFechaAportacion(request.getFechaAportacion());
        aportacion.setDescripcion(normalizarDescripcion(request.getDescripcion()));

        Aportacion actualizada = aportacionRepository.save(aportacion);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.APORTACION,
            actualizada.getId(),
            TipoOperacionHistorial.EDICION,
            datosAnteriores,
            obtenerDatosAportacion(actualizada)
        );

        actualizarEstadoMeta(meta);

        return aportacionMapper.toResponse(actualizada);
    }

    @Override
    public void eliminar(UUID metaId, UUID aportacionId) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        MetaFinanciera meta = buscarMeta(metaId, usuarioId);

        validarMetaNoCancelada(meta);

        Aportacion aportacion = buscarAportacion(aportacionId, metaId);

        Map<String, Object> datosAnteriores = obtenerDatosAportacion(aportacion);

        aportacion.setFechaEliminacion(Instant.now());

        Aportacion aportacionEliminada = aportacionRepository.save(aportacion);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.APORTACION,
            aportacionEliminada.getId(),
            TipoOperacionHistorial.ELIMINACION,
            datosAnteriores,
            obtenerDatosAportacion(aportacionEliminada)
        );

        actualizarEstadoMeta(meta);
    }


    private MetaFinanciera buscarMeta(UUID metaId, UUID usuarioId) {

        return metaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(metaId, usuarioId)
            .orElseThrow(MetaNoEncontradaException::new);
    }

    private Aportacion buscarAportacion(UUID aportacionId, UUID metaId) {

        return aportacionRepository.findByIdAndMetaIdAndFechaEliminacionIsNull(aportacionId, metaId)
            .orElseThrow(AportacionNoEncontradaException::new);
    }

    private void validarMetaActiva(MetaFinanciera meta) {

        if (meta.getEstado() != EstadoMetaFinanciera.ACTIVA) {
            throw new MetaEstadoInvalidoException("La meta no está activa y no permite modificar aportaciones");
        }
    }

    private void validarMetaNoCancelada(MetaFinanciera meta) {

        if (meta.getEstado() == EstadoMetaFinanciera.CANCELADA) {
            throw new MetaEstadoInvalidoException(
                    "No se pueden modificar aportaciones de una meta cancelada");
        }
    }

    private void validarMontoDisponible(BigDecimal totalActual, BigDecimal nuevoMonto, BigDecimal montoObjetivo) {

        BigDecimal nuevoTotal = totalActual.add(nuevoMonto);

        if (nuevoTotal.compareTo(montoObjetivo) > 0) {
            throw new AportacionSuperaObjetivoException();
        }
    }

    private void actualizarEstadoMeta(MetaFinanciera meta) {

        EstadoMetaFinanciera estadoAnterior = meta.getEstado();

        BigDecimal totalAportado = aportacionRepository.calcularTotalAportado(meta.getId());

        if (totalAportado.compareTo(meta.getMontoObjetivo()) >= 0) {
            meta.setEstado(EstadoMetaFinanciera.COMPLETADA);
        } else {
            meta.setEstado(EstadoMetaFinanciera.ACTIVA);
        }

        if (estadoAnterior != meta.getEstado()) {

            metaRepository.save(meta);

            historialCambioService.registrar(
                    meta.getUsuarioId(),
                    TipoEntidadHistorial.META_FINANCIERA,
                    meta.getId(),
                    TipoOperacionHistorial.EDICION,
                    Map.of("estado", estadoAnterior),
                    Map.of("estado", meta.getEstado())
            );
        }
    }

    private String normalizarDescripcion(String descripcion) {

        if (descripcion == null || descripcion.isBlank()) {
            return null;
        }

        return descripcion.trim();
    }


    private Map<String, Object> obtenerDatosAportacion(Aportacion aportacion) {

        Map<String, Object> datos = new LinkedHashMap<>();

        datos.put("metaId", aportacion.getMeta().getId());
        datos.put("monto", aportacion.getMonto());
        datos.put("descripcion", aportacion.getDescripcion());
        datos.put("fechaAportacion", aportacion.getFechaAportacion());
        datos.put("fechaEliminacion", aportacion.getFechaEliminacion());

        return datos;
    }

}
