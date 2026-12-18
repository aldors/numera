package com.aldo.finance_service.mapper;

import org.springframework.stereotype.Component;

import com.aldo.finance_service.dto.movimiento.MovimientoResponse;
import com.aldo.finance_service.entity.Movimiento;

@Component
public class MovimientoMapper {

    public MovimientoResponse toResponse(Movimiento movimiento) {

        return MovimientoResponse.builder()
            .id(movimiento.getId())
            .tipo(movimiento.getTipo())
            .cuentaId(movimiento.getCuenta().getId())
            .cuentaNombre(movimiento.getCuenta().getNombre())
            .cuentaDestinoId(
                movimiento.getCuentaDestino() != null
                    ? movimiento.getCuentaDestino().getId()
                    : null
            )
            .cuentaDestinoNombre(
                movimiento.getCuentaDestino() != null
                    ? movimiento.getCuentaDestino().getNombre()
                    : null
            )

            .categoriaId(
                movimiento.getCategoria() != null
                    ? movimiento.getCategoria().getId()
                    : null
            )
            .categoriaNombre(
                movimiento.getCategoria() != null
                    ? movimiento.getCategoria().getNombre()
                    : null
            )
            .monto(movimiento.getMonto())
            .descripcion(movimiento.getDescripcion())
            .fechaMovimiento(movimiento.getFechaMovimiento())
            .fechaCreacion(movimiento.getFechaCreacion())
            .fechaActualizacion(movimiento.getFechaActualizacion())
            .build();
    }
}