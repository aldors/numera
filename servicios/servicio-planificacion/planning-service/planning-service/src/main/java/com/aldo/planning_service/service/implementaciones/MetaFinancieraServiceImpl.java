package com.aldo.planning_service.service.implementaciones;

import com.aldo.planning_service.dto.metaFinanciera.ActualizarMetaFinancieraRequest;
import com.aldo.planning_service.dto.metaFinanciera.MetaFinancieraRequest;
import com.aldo.planning_service.dto.metaFinanciera.MetaFinancieraResponse;
import com.aldo.planning_service.entity.MetaFinanciera;
import com.aldo.planning_service.enums.EstadoMetaFinanciera;
import com.aldo.planning_service.enums.TipoEntidadHistorial;
import com.aldo.planning_service.enums.TipoOperacionHistorial;
import com.aldo.planning_service.exception.MetaConAportacionesException;
import com.aldo.planning_service.exception.MetaEstadoInvalidoException;
import com.aldo.planning_service.exception.MetaNoEncontradaException;
import com.aldo.planning_service.mapper.MetaFinancieraMapper;
import com.aldo.planning_service.repository.AportacionRepository;
import com.aldo.planning_service.repository.MetaFinancieraRepository;
import com.aldo.planning_service.security.CurrentUserService;
import com.aldo.planning_service.service.interfaces.HistorialCambioService;
import com.aldo.planning_service.service.interfaces.MetaFinancieraService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class MetaFinancieraServiceImpl implements MetaFinancieraService {

    private final MetaFinancieraRepository metaRepository;
    private final AportacionRepository aportacionRepository;
    private final MetaFinancieraMapper metaMapper;
    private final CurrentUserService currentUserService;
    private final HistorialCambioService historialCambioService;

    @Override
    public MetaFinancieraResponse crear(MetaFinancieraRequest request) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        String descripcion = normalizarDescripcion(request.getDescripcion());
        MetaFinanciera meta = metaMapper.toEntity(request, usuarioId, descripcion, EstadoMetaFinanciera.ACTIVA);

        MetaFinanciera metaGuardada = metaRepository.save(meta);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.META_FINANCIERA,
            metaGuardada.getId(),
            TipoOperacionHistorial.CREACION,
            null,
            obtenerDatosMetaFinanciera(metaGuardada)
        );

        return construirResponse(metaGuardada);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MetaFinancieraResponse> listar() {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        return metaRepository.findAllByUsuarioIdAndFechaEliminacionIsNull(usuarioId)
                .stream()
                .map(this::construirResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MetaFinancieraResponse> listarPorEstado(EstadoMetaFinanciera estado) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        return metaRepository.findAllByUsuarioIdAndEstadoAndFechaEliminacionIsNull(usuarioId, estado)
                .stream()
                .map(this::construirResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MetaFinancieraResponse buscarPorId(UUID id) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        MetaFinanciera meta = buscarMeta(id, usuarioId);
        return construirResponse(meta);
    }

    @Override
    public MetaFinancieraResponse actualizar(UUID id, ActualizarMetaFinancieraRequest request) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        MetaFinanciera meta = buscarMeta(id, usuarioId);

        Map<String, Object> datosAnteriores = obtenerDatosMetaFinanciera(meta);

        meta.setNombre(request.getNombre().trim());
        meta.setDescripcion(normalizarDescripcion(request.getDescripcion()));
        meta.setMontoObjetivo(request.getMontoObjetivo());
        meta.setFechaObjetivo(request.getFechaObjetivo());

        actualizarEstado(meta);

        MetaFinanciera actualizada = metaRepository.save(meta);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.META_FINANCIERA,
            actualizada.getId(),
            TipoOperacionHistorial.EDICION,
            datosAnteriores,
            obtenerDatosMetaFinanciera(actualizada)
        );

        return construirResponse(actualizada);
    }

    @Override
    public void cancelar(UUID id) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        MetaFinanciera meta = buscarMeta(id, usuarioId);

        if (meta.getEstado() != EstadoMetaFinanciera.ACTIVA) {
            throw new MetaEstadoInvalidoException("Solamente se pueden cancelar metas que estén activas");
        }

        Map<String, Object> datosAnteriores = obtenerDatosMetaFinanciera(meta);

        meta.setEstado(EstadoMetaFinanciera.CANCELADA);

        MetaFinanciera actualizada = metaRepository.save(meta);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.META_FINANCIERA,
            actualizada.getId(),
            TipoOperacionHistorial.EDICION,
            datosAnteriores,
            obtenerDatosMetaFinanciera(actualizada)
        );
    }

    @Override
    public void eliminar(UUID id) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        MetaFinanciera meta = buscarMeta(id, usuarioId);

        if (aportacionRepository.existsByMetaIdAndFechaEliminacionIsNull(id)) {
            throw new MetaConAportacionesException();
        }

        Map<String, Object> datosAnteriores = obtenerDatosMetaFinanciera(meta);

        meta.setFechaEliminacion(Instant.now());

        MetaFinanciera metaEliminada = metaRepository.save(meta);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.META_FINANCIERA,
            metaEliminada.getId(),
            TipoOperacionHistorial.ELIMINACION,
            datosAnteriores,
            obtenerDatosMetaFinanciera(metaEliminada)
        );
    }


    private MetaFinanciera buscarMeta(UUID id, UUID usuarioId) {

        return metaRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(id, usuarioId)
            .orElseThrow(MetaNoEncontradaException::new);
    }

    private MetaFinancieraResponse construirResponse(MetaFinanciera meta) {

        BigDecimal totalAportado = aportacionRepository.calcularTotalAportado(meta.getId());

        return metaMapper.toResponse(meta, totalAportado);
    }

    private void actualizarEstado(MetaFinanciera meta) {

        if (meta.getEstado() == EstadoMetaFinanciera.CANCELADA) {
            return;
        }

        BigDecimal totalAportado = aportacionRepository.calcularTotalAportado(meta.getId());

        if (totalAportado.compareTo(meta.getMontoObjetivo()) >= 0) {
            meta.setEstado(EstadoMetaFinanciera.COMPLETADA);
        } else {
            meta.setEstado(EstadoMetaFinanciera.ACTIVA);
        }
    }

    private String normalizarDescripcion(String descripcion) {

        if (descripcion == null || descripcion.isBlank()) {
            return null;
        }

        return descripcion.trim();
    }


    private Map<String, Object> obtenerDatosMetaFinanciera(MetaFinanciera meta) {

        Map<String, Object> datos = new LinkedHashMap<>();

        datos.put("nombre", meta.getNombre());
        datos.put("descripcion", meta.getDescripcion());
        datos.put("montoObjetivo", meta.getMontoObjetivo());
        datos.put("fechaObjetivo", meta.getFechaObjetivo());
        datos.put("estado", meta.getEstado());
        datos.put("fechaEliminacion", meta.getFechaEliminacion());

        return datos;
    }

}