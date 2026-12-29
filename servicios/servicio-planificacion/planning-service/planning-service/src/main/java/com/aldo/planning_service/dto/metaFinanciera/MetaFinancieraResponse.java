package com.aldo.planning_service.dto.metaFinanciera;

import com.aldo.planning_service.enums.EstadoMetaFinanciera;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class MetaFinancieraResponse {

    private UUID id;
    private String nombre;
    private String descripcion;
    private BigDecimal montoObjetivo;
    private BigDecimal totalAportado;
    private BigDecimal porcentajeProgreso;
    private LocalDate fechaObjetivo;
    private EstadoMetaFinanciera estado;
    private Instant fechaCreacion;
    private Instant fechaActualizacio;
}
