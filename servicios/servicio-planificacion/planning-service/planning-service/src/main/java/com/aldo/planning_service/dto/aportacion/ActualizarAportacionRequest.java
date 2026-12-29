package com.aldo.planning_service.dto.aportacion;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ActualizarAportacionRequest {
    
    @NotNull(message = "El monto es obligatorio")
    @DecimalMin(value = "0.00", inclusive = false, message = "El monto debe ser mayor que cero")
    @Digits(integer = 17, fraction = 2, message = "El monto debe tener como máximo 17 enteros y 2 decimales")
    private BigDecimal monto;

    @NotNull(message = "La fecha de aportación es obligatoria")
    private LocalDate fechaAportacion;

    @Size(max = 300, message = "La descripción no puede superar 300 caracteres")
    private String descripcion;

}
