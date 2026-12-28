package com.aldo.planning_service.service.implementaciones;

import com.aldo.planning_service.dto.presupuesto.ActualizarPresupuestoRequest;
import com.aldo.planning_service.dto.presupuesto.PresupuestoRequest;
import com.aldo.planning_service.dto.presupuesto.PresupuestoResponse;
import com.aldo.planning_service.entity.Presupuesto;
import com.aldo.planning_service.exception.PresupuestoDatosInvalidosException;
import com.aldo.planning_service.exception.PresupuestoNoEncontradoException;
import com.aldo.planning_service.exception.PresupuestoSuperpuestoException;
import com.aldo.planning_service.mapper.PresupuestoMapper;
import com.aldo.planning_service.repository.PresupuestoRepository;
import com.aldo.planning_service.security.CurrentUserService;
import com.aldo.planning_service.service.interfaces.PresupuestoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class PresupuestoServiceImpl implements PresupuestoService {

    private final PresupuestoRepository presupuestoRepository;
    private final PresupuestoMapper presupuestoMapper;
    private final CurrentUserService currentUserService;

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

        return presupuestoMapper.toResponse(presupuestoRepository.save(presupuesto));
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

        return presupuestoMapper.toResponse(actualizado);
    }

    @Override
    public void eliminar(UUID id) {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        Presupuesto presupuesto = buscarPresupuesto(id, usuarioId);
        presupuesto.setFechaEliminacion(Instant.now());

        presupuestoRepository.save(presupuesto);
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
}
