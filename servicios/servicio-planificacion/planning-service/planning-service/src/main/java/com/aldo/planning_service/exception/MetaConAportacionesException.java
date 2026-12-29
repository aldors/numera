package com.aldo.planning_service.exception;

public class MetaConAportacionesException extends RuntimeException {

    public MetaConAportacionesException() {
        super("No se puede eliminar una meta que tiene aportaciones activas");
    }
}
