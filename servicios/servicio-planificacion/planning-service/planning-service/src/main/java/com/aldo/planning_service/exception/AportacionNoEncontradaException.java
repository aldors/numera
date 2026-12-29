package com.aldo.planning_service.exception;

public class AportacionNoEncontradaException extends RuntimeException {

    public AportacionNoEncontradaException() {
        super("La aportación no existe o no pertenece a la meta");
    }
}
