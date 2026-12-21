package com.aldo.finance_service.mapper;

import org.springframework.stereotype.Component;

import com.aldo.finance_service.dto.historial.HistorialCambioResponse;
import com.aldo.finance_service.entity.HistorialCambio;

@Component
public class HistorialCambioMapper {
    
    public HistorialCambioResponse toResponse(HistorialCambio historial){
       
        return HistorialCambioResponse.builder()
        .id(historial.getId())
        .entidad(historial.getEntidad())
        .entidadId(historial.getEntidadId())
        .operacion(historial.getOperacion())
        .datosAnteriores(historial.getDatosAnteriores())
        .datosNuevos(historial.getDatosNuevos())
        .fechaCambio(historial.getFechaCambio())
        .build();
    }
}
