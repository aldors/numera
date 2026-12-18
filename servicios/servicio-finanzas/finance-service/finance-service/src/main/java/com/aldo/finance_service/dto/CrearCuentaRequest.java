package com.aldo.finance_service.dto;

import java.math.BigDecimal;

import com.aldo.finance_service.enums.TipoCuenta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CrearCuentaRequest {

    @NotBlank(message = "El nombre de la cuenta es obligatorio")
    @Size(max = 80, message = "El nombre no puede superar los 80 caracteres")
    private String nombre;

    @NotNull(message = "El tipo de cuenta es obligatorio")
    private TipoCuenta tipo;

    private BigDecimal saldoInicial;

    private BigDecimal limiteCredito;

    private BigDecimal deudaActual;
}
