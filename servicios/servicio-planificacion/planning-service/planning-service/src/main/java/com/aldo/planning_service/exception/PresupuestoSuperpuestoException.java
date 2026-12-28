package com.aldo.planning_service.exception;

public class PresupuestoSuperpuestoException extends RuntimeException {

    public PresupuestoSuperpuestoException() {
        super("Ya existe un presupuesto para esta categoría en un periodo que se superpone");
    }
}