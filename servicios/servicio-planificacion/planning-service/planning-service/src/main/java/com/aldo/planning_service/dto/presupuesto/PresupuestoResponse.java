package com.aldo.planning_service.dto.presupuesto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PresupuestoResponse {

    private UUID id;
    private UUID categoriaId;
    private BigDecimal montoLimite;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private Instant fechaCreacion;
    private Instant fechaActualizacion;
}