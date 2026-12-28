package com.aldo.planning_service.exception;

public class PresupuestoNoEncontradoException extends RuntimeException {

    public PresupuestoNoEncontradoException() {
        super("El presupuesto no existe o no pertenece al usuario");
    }
}
