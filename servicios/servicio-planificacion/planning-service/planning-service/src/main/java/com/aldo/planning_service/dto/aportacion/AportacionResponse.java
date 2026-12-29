package com.aldo.planning_service.dto.aportacion;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AportacionResponse {

    private UUID id;
    private UUID metaId;
    private BigDecimal monto;
    private LocalDate fechaAportacion;
    private String descripcion;
    private Instant fechaCreacion;
    private Instant fechaActualizacion;
}
