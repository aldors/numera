package com.aldo.planning_service.mapper;

import org.springframework.stereotype.Component;

import com.aldo.planning_service.dto.historial.HistorialCambioResponse;
import com.aldo.planning_service.entity.HistorialCambio;

@Component
public class HistorialCambioMapper {
    
    public HistorialCambioResponse toResponse(HistorialCambio historial) {

        return new HistorialCambioResponse(
            historial.getId(),
            historial.getEntidad(),
            historial.getEntidadId(),
            historial.getOperacion(),
            historial.getDatosAnteriores(),
            historial.getDatosNuevos(),
            historial.getFechaCambio()
        );
    }
}
