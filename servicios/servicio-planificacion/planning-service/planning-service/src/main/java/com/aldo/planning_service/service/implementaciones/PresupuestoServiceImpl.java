package com.aldo.planning_service.service.implementaciones;

import com.aldo.planning_service.dto.presupuesto.ActualizarPresupuestoRequest;
import com.aldo.planning_service.dto.presupuesto.PresupuestoRequest;
import com.aldo.planning_service.dto.presupuesto.PresupuestoResponse;
import com.aldo.planning_service.entity.Presupuesto;
import com.aldo.planning_service.enums.TipoEntidadHistorial;
import com.aldo.planning_service.enums.TipoOperacionHistorial;
import com.aldo.planning_service.exception.PresupuestoDatosInvalidosException;
import com.aldo.planning_service.exception.PresupuestoNoEncontradoException;
import com.aldo.planning_service.exception.PresupuestoSuperpuestoException;
import com.aldo.planning_service.mapper.PresupuestoMapper;
import com.aldo.planning_service.repository.PresupuestoRepository;
import com.aldo.planning_service.security.CurrentUserService;
import com.aldo.planning_service.service.interfaces.HistorialCambioService;
import com.aldo.planning_service.service.interfaces.PresupuestoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class PresupuestoServiceImpl implements PresupuestoService {

    private final PresupuestoRepository presupuestoRepository;
    private final PresupuestoMapper presupuestoMapper;
    private final CurrentUserService currentUserService;
    private final HistorialCambioService historialCambioService;

    @Override
    public PresupuestoResponse crear(PresupuestoRequest presupuestoRequest) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        validarFechas(presupuestoRequest.getFechaInicio(), presupuestoRequest.getFechaFin());

        validarSuperposicion(
                usuarioId,
                presupuestoRequest.getCategoriaId(),
                presupuestoRequest.getFechaInicio(),
                presupuestoRequest.getFechaFin(),
                null
        );

        Presupuesto presupuesto = presupuestoMapper.toEntity(usuarioId, presupuestoRequest);

        Presupuesto presupuestoGuardado = presupuestoRepository.save(presupuesto);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.PRESUPUESTO,
            presupuestoGuardado.getId(),
            TipoOperacionHistorial.CREACION,
            null,
            obtenerDatosPresupuesto(presupuestoGuardado)
        );

        return presupuestoMapper.toResponse(presupuestoGuardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PresupuestoResponse> listar() {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        return presupuestoRepository.findAllByUsuarioIdAndFechaEliminacionIsNull(usuarioId)
                .stream()
                .map(presupuestoMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PresupuestoResponse buscarPorId(UUID id) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();
        Presupuesto presupuesto = buscarPresupuesto(id, usuarioId);

        return presupuestoMapper.toResponse(presupuesto);
    }

    @Override
    public PresupuestoResponse actualizar(UUID id, ActualizarPresupuestoRequest ActualizarPresupuestorequest) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        Presupuesto presupuesto = buscarPresupuesto(id, usuarioId);

        Map<String, Object> datosAnteriores =  obtenerDatosPresupuesto(presupuesto);

        validarFechas(ActualizarPresupuestorequest.getFechaInicio(), ActualizarPresupuestorequest.getFechaFin());

        validarSuperposicion(
                usuarioId,
                ActualizarPresupuestorequest.getCategoriaId(),
                ActualizarPresupuestorequest.getFechaInicio(),
                ActualizarPresupuestorequest.getFechaFin(),
                id
        );

        presupuesto.setCategoriaId(ActualizarPresupuestorequest.getCategoriaId());
        presupuesto.setMontoLimite(ActualizarPresupuestorequest.getMontoLimite());
        presupuesto.setFechaInicio(ActualizarPresupuestorequest.getFechaInicio());
        presupuesto.setFechaFin(ActualizarPresupuestorequest.getFechaFin());

        Presupuesto actualizado = presupuestoRepository.save(presupuesto);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.PRESUPUESTO,
            actualizado.getId(),
            TipoOperacionHistorial.EDICION,
            datosAnteriores,
            obtenerDatosPresupuesto(actualizado)
        );

        return presupuestoMapper.toResponse(actualizado);
    }

    @Override
    public void eliminar(UUID id) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        Presupuesto presupuesto = buscarPresupuesto(id, usuarioId);

        Map<String, Object> datosAnteriores = obtenerDatosPresupuesto(presupuesto);

        presupuesto.setFechaEliminacion(Instant.now());

        Presupuesto presupuestoEliminado = presupuestoRepository.save(presupuesto);

        historialCambioService.registrar(
            usuarioId,
            TipoEntidadHistorial.PRESUPUESTO,
            presupuestoEliminado.getId(),
            TipoOperacionHistorial.ELIMINACION,
            datosAnteriores,
            obtenerDatosPresupuesto(presupuestoEliminado)
        );
    }

    
    private Presupuesto buscarPresupuesto(UUID id, UUID usuarioId) {

        return presupuestoRepository.findByIdAndUsuarioIdAndFechaEliminacionIsNull(id, usuarioId)
                .orElseThrow(PresupuestoNoEncontradoException::new);
    }

    private void validarFechas(LocalDate fechaInicio, LocalDate fechaFin) {

        if (fechaFin.isBefore(fechaInicio)) {
            throw new PresupuestoDatosInvalidosException("La fecha de fin no puede ser anterior a la fecha de inicio");
        }
    }

    private void validarSuperposicion(UUID usuarioId, UUID categoriaId, LocalDate fechaInicio, LocalDate fechaFin, UUID presupuestoId) {

        boolean existe = presupuestoRepository.existePresupuestoSuperpuesto(usuarioId, categoriaId, fechaInicio, fechaFin, presupuestoId);

        if (existe) {
            throw new PresupuestoSuperpuestoException();
        }
    }


    private Map<String, Object> obtenerDatosPresupuesto(Presupuesto presupuesto) {

        Map<String, Object> datos = new LinkedHashMap<>();

        datos.put("categoriaId", presupuesto.getCategoriaId());
        datos.put("montoLimite", presupuesto.getMontoLimite());
        datos.put("fechaInicio", presupuesto.getFechaInicio());
        datos.put("fechaFin", presupuesto.getFechaFin());
        datos.put("fechaEliminacion", presupuesto.getFechaEliminacion());

        return datos;
    }

}
