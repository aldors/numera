package com.aldo.finance_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class CategoriaConMovimientosException extends RuntimeException {

    public CategoriaConMovimientosException() {
        super("No se puede eliminar una categoría asociada a movimientos");
    }
}