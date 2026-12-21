package com.aldo.finance_service.service.interfaces;

import java.util.List;
import java.util.UUID;

import com.aldo.finance_service.dto.historial.HistorialCambioResponse;
import com.aldo.finance_service.enums.TipoEntidadHistorial;
import com.aldo.finance_service.enums.TipoOperacionHistorial;

public interface HistorialCambioService {

    void registrar(UUID usuarioId, TipoEntidadHistorial entidad,
                    UUID entidadId, TipoOperacionHistorial operacion,
                    Object datosAnteriores, Object datosNuevos);

    List<HistorialCambioResponse> listar();
    List<HistorialCambioResponse> listarPorEntidad(TipoEntidadHistorial entidad, UUID entidadId);
}
