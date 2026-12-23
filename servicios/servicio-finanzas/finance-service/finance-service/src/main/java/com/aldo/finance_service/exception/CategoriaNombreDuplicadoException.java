package com.aldo.finance_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class CategoriaNombreDuplicadoException extends RuntimeException {

    public CategoriaNombreDuplicadoException() {
        super("Ya existe una categoría disponible con ese nombre y tipo");
    }
}