package com.aldo.finance_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class DatosCuentaInvalidosException extends RuntimeException {

    public DatosCuentaInvalidosException(String mensaje) {
        super(mensaje);
    }
}