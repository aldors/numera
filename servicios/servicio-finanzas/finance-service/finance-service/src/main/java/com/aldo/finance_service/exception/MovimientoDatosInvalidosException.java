package com.aldo.finance_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class MovimientoDatosInvalidosException extends RuntimeException {

    public MovimientoDatosInvalidosException(String mensaje) {
        super(mensaje);
    }
}
