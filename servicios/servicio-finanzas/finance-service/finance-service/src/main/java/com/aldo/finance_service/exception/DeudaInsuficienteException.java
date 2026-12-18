package com.aldo.finance_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class DeudaInsuficienteException extends RuntimeException {

    public DeudaInsuficienteException() {
        super("El monto del pago supera la deuda actual de la tarjeta");
    }
}
