package com.aldo.auth_service.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.aldo.auth_service.exception.ApiError.ApiError;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

        private final ObjectMapper objectMapper;

	@Override
	public void handle(HttpServletRequest request,
                                HttpServletResponse response,
			        AccessDeniedException accessDeniedException) throws IOException, ServletException {

                ApiError apiError = new ApiError(
                        HttpServletResponse.SC_FORBIDDEN,
                        "Acceso denegado",
                        List.of("No tienes permisos para acceder a este recurso")
                );

                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setCharacterEncoding(StandardCharsets.UTF_8.name());

                objectMapper.writeValue(response.getOutputStream(), apiError);
        
	}
    
}
