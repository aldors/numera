package com.aldo.finance_service.mapper;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.aldo.finance_service.dto.CuentaResponse;
import com.aldo.finance_service.entity.Cuenta;
import com.aldo.finance_service.enums.TipoCuenta;

@Component
public class CuentaMapper {

    public CuentaResponse toResponse(Cuenta cuenta) {

        BigDecimal disponible = cuenta.getSaldoActual();

        if (cuenta.getTipo() == TipoCuenta.CREDITO) {
            disponible = cuenta.getLimiteCredito().subtract(cuenta.getDeudaActual());
        }

        return CuentaResponse.builder()
            .id(cuenta.getId())
            .nombre(cuenta.getNombre())
            .tipo(cuenta.getTipo())
            .saldoInicial(cuenta.getSaldoInicial())
            .saldoActual(cuenta.getSaldoActual())
            .limiteCredito(cuenta.getLimiteCredito())
            .deudaActual(cuenta.getDeudaActual())
            .disponible(disponible)
            .fechaCreacion(cuenta.getFechaCreacion())
            .fechaActualizacion(cuenta.getFechaActualizacion())
            .build();
    }
}