package com.aldo.finance_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class SaldoInsuficienteException extends RuntimeException {

    public SaldoInsuficienteException() {
        super("La cuenta no tiene saldo suficiente para realizar el movimiento");
    }
}
