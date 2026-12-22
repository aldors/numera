package com.aldo.finance_service.exception.ApiError;

import java.time.Instant;
import java.util.List;

import lombok.Getter;

@Getter
public class ApiError {
    
    private int status;
    private String message;
    private Instant timestamp;
    private List<String> errors;

    public ApiError(int status, String message, List<String> errors) {
        this.status = status;
        this.message = message;
        this.timestamp = Instant.now();
        this.errors = errors;
    }
}
