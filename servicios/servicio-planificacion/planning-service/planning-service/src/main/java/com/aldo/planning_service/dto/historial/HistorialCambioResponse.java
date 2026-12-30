package com.aldo.planning_service.dto.historial;

import java.time.Instant;
import java.util.UUID;

import com.aldo.planning_service.enums.TipoEntidadHistorial;
import com.aldo.planning_service.enums.TipoOperacionHistorial;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class HistorialCambioResponse {

    private UUID id;
    private TipoEntidadHistorial entidad;
    private UUID entidadId;
    private TipoOperacionHistorial operacion;
    private String datosAnteriores;
    private String datosNuevos;
    private Instant fechaCambio;
}
