package com.aldo.auth_service.exception;

public class EmailExistenteException extends RuntimeException {

    public EmailExistenteException() {
        super("El correo electrónico ya está registrado");
    }
}
