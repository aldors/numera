package com.aldo.planning_service.service.interfaces;

import com.aldo.planning_service.dto.historial.HistorialCambioResponse;
import com.aldo.planning_service.enums.TipoEntidadHistorial;
import com.aldo.planning_service.enums.TipoOperacionHistorial;

import java.util.List;
import java.util.UUID;

public interface HistorialCambioService {

    void registrar(UUID usuarioId, TipoEntidadHistorial entidad,
                    UUID entidadId, TipoOperacionHistorial operacion,
                    Object datosAnteriores, Object datosNuevos);

    List<HistorialCambioResponse> listar();
    List<HistorialCambioResponse> listarPorEntidad(TipoEntidadHistorial entidad, UUID entidadId);
}