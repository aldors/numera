package com.aldo.finance_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class CuentaConMovimientosException extends RuntimeException {

    public CuentaConMovimientosException() {
        super("No se puede eliminar una cuenta que tiene movimientos asociados");
    }
}