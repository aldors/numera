package com.aldo.finance_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class LimiteCreditoExcedidoException extends RuntimeException {

    public LimiteCreditoExcedidoException() {
        super("El movimiento supera el límite de crédito disponible");
    }
}
