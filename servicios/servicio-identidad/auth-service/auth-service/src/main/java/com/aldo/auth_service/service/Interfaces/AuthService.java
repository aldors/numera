package com.aldo.auth_service.service.Interfaces;

import com.aldo.auth_service.dtos.auth.RegistroRequest;
import com.aldo.auth_service.dtos.auth.RegistroResponse;

public interface AuthService {
    public RegistroResponse registro(RegistroRequest registroRequest);
    
}
