package com.aldo.planning_service.service.implementaciones;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aldo.planning_service.dto.aportacion.ActualizarAportacionRequest;
import com.aldo.planning_service.dto.aportacion.AportacionRequest;
import com.aldo.planning_service.dto.aportacion.AportacionResponse;
import com.aldo.planning_service.entity.Aportacion;
import com.aldo.planning_service.entity.MetaFinanciera;
import com.aldo.planning_service.enums.EstadoMetaFinanciera;
import com.aldo.planning_service.exception.AportacionNoEncontradaException;
import com.aldo.planning_service.exception.AportacionSuperaObjetivoException;
import com.aldo.planning_service.exception.MetaEstadoInvalidoException;
import com.aldo.planning_service.exception.MetaNoEncontradaException;
import com.aldo.planning_service.mapper.AportacionMapper;
import com.aldo.planning_service.repository.AportacionRepository;
import com.aldo.planning_service.repository.MetaFinancieraRepository;
import com.aldo.planning_service.security.CurrentUserService;
import com.aldo.planning_service.service.interfaces.AportacionService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class AportacionServiceImpl implements AportacionService {

    private final AportacionRepository aportacionRepository;
    private final MetaFinancieraRepository metaRepository;
    private final AportacionMapper aportacionMapper;
    private final CurrentUserService currentUserService;

    @Override
    public AportacionResponse crear(UUID metaId, AportacionRequest request) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        MetaFinanciera meta = buscarMeta(metaId, usuarioId);

        validarMetaActiva(meta);

        BigDecimal totalActual = aportacionRepository.calcularTotalAportado(metaId);

        validarMontoDisponible(totalActual, request.getMonto(), meta.getMontoObjetivo());

        String descripcion = normalizarDescripcion(request.getDescripcion());
        Aportacion aportacion = aportacionMapper.toEntity(request, meta, descripcion);

        actualizarEstadoMeta(meta);

        return aportacionMapper.toResponse(aportacionRepository.save(aportacion));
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

        aportacion.setMonto(request.getMonto());
        aportacion.setFechaAportacion(request.getFechaAportacion());
        aportacion.setDescripcion(normalizarDescripcion(request.getDescripcion()));

        Aportacion actualizada = aportacionRepository.save(aportacion);

        actualizarEstadoMeta(meta);

        return aportacionMapper.toResponse(actualizada);
    }

    @Override
    public void eliminar(UUID metaId, UUID aportacionId) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        MetaFinanciera meta = buscarMeta(metaId, usuarioId);

        validarMetaNoCancelada(meta);

        Aportacion aportacion = buscarAportacion(aportacionId, metaId);

        aportacion.setFechaEliminacion(Instant.now());

        aportacionRepository.save(aportacion);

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

        BigDecimal totalAportado = aportacionRepository.calcularTotalAportado(meta.getId());

        if (totalAportado.compareTo(meta.getMontoObjetivo()) >= 0) {
            meta.setEstado(EstadoMetaFinanciera.COMPLETADA);
        } else {
            meta.setEstado(EstadoMetaFinanciera.ACTIVA);
        }

        metaRepository.save(meta);
    }

    private String normalizarDescripcion(String descripcion) {

        if (descripcion == null || descripcion.isBlank()) {
            return null;
        }

        return descripcion.trim();
    }
}
