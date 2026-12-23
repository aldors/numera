package com.aldo.finance_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.FORBIDDEN)
public class CategoriaPredeterminadaException extends RuntimeException {

    public CategoriaPredeterminadaException() {
        super("No se pueden modificar ni eliminar categorías predeterminadas");
    }
}