package com.aldo.finance_service.dto.historial;

import java.time.Instant;
import java.util.UUID;

import com.aldo.finance_service.enums.TipoEntidadHistorial;
import com.aldo.finance_service.enums.TipoOperacionHistorial;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class HistorialCambioResponse {
    
    private UUID id;
    private TipoEntidadHistorial entidad;
    private UUID entidadId;
    private TipoOperacionHistorial operacion;
    private String datosAnteriores;
    private String datosNuevos;
    private Instant fechaCambio;
}
