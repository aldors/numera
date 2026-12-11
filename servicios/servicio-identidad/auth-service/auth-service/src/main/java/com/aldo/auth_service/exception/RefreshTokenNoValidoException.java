package com.aldo.auth_service.exception;

public class RefreshTokenNoValidoException extends RuntimeException {
    public RefreshTokenNoValidoException(){
        super("Refresh Token no válido");
    }
}
