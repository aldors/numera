package com.aldo.auth_service.exception;

public class RefreshTokenNoEncontradoException extends RuntimeException {
    public RefreshTokenNoEncontradoException(){
        super("Refresh Token no encontrado");
    }
}
