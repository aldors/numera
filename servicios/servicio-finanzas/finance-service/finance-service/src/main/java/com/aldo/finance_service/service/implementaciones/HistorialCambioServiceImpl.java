package com.aldo.finance_service.service.implementaciones;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aldo.finance_service.dto.historial.HistorialCambioResponse;
import com.aldo.finance_service.entity.HistorialCambio;
import com.aldo.finance_service.enums.TipoEntidadHistorial;
import com.aldo.finance_service.enums.TipoOperacionHistorial;
import com.aldo.finance_service.mapper.HistorialCambioMapper;
import com.aldo.finance_service.repository.HistorialCambioRepository;
import com.aldo.finance_service.security.CurrentUserService;
import com.aldo.finance_service.service.interfaces.HistorialCambioService;

import lombok.RequiredArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class HistorialCambioServiceImpl implements HistorialCambioService {

    private final HistorialCambioRepository historialCambioRepository;
    private final ObjectMapper objectMapper;
    private final CurrentUserService currentUserService;
    private final HistorialCambioMapper historialCambioMapper;

    @Override
    public void registrar(UUID usuarioId, TipoEntidadHistorial entidad,
                            UUID entidadId, TipoOperacionHistorial operacion,
                            Object datosAnteriores, Object datosNuevos) {

        HistorialCambio historial = HistorialCambio.builder()
            .usuarioId(usuarioId)
            .entidad(entidad)
            .entidadId(entidadId)
            .operacion(operacion)
            .datosAnteriores(convertirJson(datosAnteriores))
            .datosNuevos(convertirJson(datosNuevos))
            .fechaCambio(Instant.now())
            .build();

        historialCambioRepository.save(historial);
    }

    private String convertirJson(Object datos) {

        if (datos == null) {
            return null;
        }

        try {
            return objectMapper.writeValueAsString(datos);
        } catch (JacksonException ex) {
            throw new IllegalStateException("No fue posible registrar los datos del historial", ex);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistorialCambioResponse> listar() {

        UUID usuarioId = currentUserService.obtenerUsuarioId();

        return historialCambioRepository.findAllByUsuarioIdOrderByFechaCambioDesc(usuarioId)
            .stream()
            .map(historialCambioMapper::toResponse)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistorialCambioResponse> listarPorEntidad(TipoEntidadHistorial entidad, UUID entidadId) {
        
        UUID usuarioId = currentUserService.obtenerUsuarioId();

        return historialCambioRepository.findAllByUsuarioIdAndEntidadAndEntidadIdOrderByFechaCambioDesc(
                usuarioId,
                entidad,
                entidadId
            )
            .stream()
            .map(historialCambioMapper::toResponse)
            .toList();
    }
    
}