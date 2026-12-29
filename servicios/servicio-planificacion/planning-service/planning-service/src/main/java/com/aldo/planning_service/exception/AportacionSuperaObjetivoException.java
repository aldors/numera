package com.aldo.planning_service.exception;

public class AportacionSuperaObjetivoException extends RuntimeException {

    public AportacionSuperaObjetivoException() {
        super("La aportación supera el monto restante de la meta financiera");
    }
}
