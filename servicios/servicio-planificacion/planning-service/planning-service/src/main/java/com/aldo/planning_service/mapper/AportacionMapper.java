package com.aldo.planning_service.mapper;

import com.aldo.planning_service.dto.aportacion.AportacionRequest;
import com.aldo.planning_service.dto.aportacion.AportacionResponse;
import com.aldo.planning_service.entity.Aportacion;
import com.aldo.planning_service.entity.MetaFinanciera;

import org.springframework.stereotype.Component;

@Component
public class AportacionMapper {

    public Aportacion toEntity(AportacionRequest aportacionRequest, MetaFinanciera meta, String descripcion){

        return Aportacion.builder()
            .meta(meta)
            .monto(aportacionRequest.getMonto())
            .fechaAportacion(aportacionRequest.getFechaAportacion())
            .descripcion(descripcion)
            .build();
    }

    public AportacionResponse toResponse(Aportacion aportacion) {

        return new AportacionResponse(
                aportacion.getId(),
                aportacion.getMeta().getId(),
                aportacion.getMonto(),
                aportacion.getFechaAportacion(),
                aportacion.getDescripcion(),
                aportacion.getFechaCreacion(),
                aportacion.getFechaActualizacion()
        );
    }
}
