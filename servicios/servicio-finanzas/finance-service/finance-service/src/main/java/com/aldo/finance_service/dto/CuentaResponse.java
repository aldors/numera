package com.aldo.finance_service.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.aldo.finance_service.enums.TipoCuenta;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CuentaResponse {

    private UUID id;
    private String nombre;
    private TipoCuenta tipo;

    private BigDecimal saldoInicial;
    private BigDecimal saldoActual;

    private BigDecimal limiteCredito;
    private BigDecimal deudaActual;
    private BigDecimal disponible;

    private Instant fechaCreacion;
    private Instant fechaActualizacion;
}
