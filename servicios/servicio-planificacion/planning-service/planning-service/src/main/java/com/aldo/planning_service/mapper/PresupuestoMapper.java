package com.aldo.planning_service.mapper;

import com.aldo.planning_service.dto.presupuesto.PresupuestoRequest;
import com.aldo.planning_service.dto.presupuesto.PresupuestoResponse;
import com.aldo.planning_service.entity.Presupuesto;

import java.util.UUID;

import org.springframework.stereotype.Component;

@Component
public class PresupuestoMapper {

    public Presupuesto toEntity(UUID usuarioId, PresupuestoRequest presupuestoRequest){

        return Presupuesto.builder()
            .usuarioId(usuarioId)
            .categoriaId(presupuestoRequest.getCategoriaId())
            .montoLimite(presupuestoRequest.getMontoLimite())
            .fechaInicio(presupuestoRequest.getFechaInicio())
            .fechaFin(presupuestoRequest.getFechaFin())
            .build();
    }

    public PresupuestoResponse toResponse(Presupuesto presupuesto) {

        return new PresupuestoResponse(
                presupuesto.getId(),
                presupuesto.getCategoriaId(),
                presupuesto.getMontoLimite(),
                presupuesto.getFechaInicio(),
                presupuesto.getFechaFin(),
                presupuesto.getFechaCreacion(),
                presupuesto.getFechaActualizacion()
        );
    }
}
