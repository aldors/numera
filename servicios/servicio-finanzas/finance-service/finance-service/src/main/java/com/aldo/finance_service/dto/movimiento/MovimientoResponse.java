package com.aldo.finance_service.dto.movimiento;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import com.aldo.finance_service.enums.TipoMovimiento;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MovimientoResponse {

    private UUID id;
    private TipoMovimiento tipo;
    private UUID cuentaId;
    private String cuentaNombre;
    private UUID cuentaDestinoId;
    private String cuentaDestinoNombre;
    private UUID categoriaId;
    private String categoriaNombre;
    private BigDecimal monto;
    private String descripcion;
    private LocalDateTime fechaMovimiento;
    private Instant fechaCreacion;
    private Instant fechaActualizacion;
}
