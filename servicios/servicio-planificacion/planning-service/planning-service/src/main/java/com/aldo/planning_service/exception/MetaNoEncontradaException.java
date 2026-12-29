package com.aldo.planning_service.exception;

public class MetaNoEncontradaException extends RuntimeException {

    public MetaNoEncontradaException() {
        super("La meta financiera no existe o no pertenece al usuario");
    }
}