package com.aldo.planning_service.exception;

public class PresupuestoDatosInvalidosException extends RuntimeException {

    public PresupuestoDatosInvalidosException(String mensaje) {
        super(mensaje);
    }
}
