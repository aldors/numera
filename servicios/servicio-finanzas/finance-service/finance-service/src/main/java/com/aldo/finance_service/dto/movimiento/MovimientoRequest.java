package com.aldo.finance_service.dto.movimiento;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.aldo.finance_service.enums.TipoMovimiento;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MovimientoRequest {
    
    @NotNull(message = "La cuenta es obligatoria")
    private UUID cuentaId;
    
    private UUID cuentaDestinoId;
    
    private UUID categoriaId;

    @NotNull(message = "El tipo de movimiento es obligatorio")
    private TipoMovimiento tipo;

    @NotNull(message = "El monto es obligatorio")
    @DecimalMin(value = "0.01", message = "El monto debe ser mayor que cero")
    @Digits(integer = 17, fraction = 2, message = "El monto debe tener máximo dos decimales")
    private BigDecimal monto;

    @Size(max = 255, message = "La descripción no puede superar 255 caracteres")
    private String descripcion;

    @NotNull(message = "La fecha del movimiento es obligatoria")
    private LocalDateTime fechaMovimiento;
}
