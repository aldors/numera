package com.aldo.auth_service.exception;

public class RefreshTokenExpiradoException extends RuntimeException {
    public RefreshTokenExpiradoException(){
        super("El Refresh Token ha expirado");
    }
}
