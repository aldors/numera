package com.aldo.planning_service.mapper;

import com.aldo.planning_service.dto.metaFinanciera.MetaFinancieraRequest;
import com.aldo.planning_service.dto.metaFinanciera.MetaFinancieraResponse;
import com.aldo.planning_service.entity.MetaFinanciera;
import com.aldo.planning_service.enums.EstadoMetaFinanciera;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Component
public class MetaFinancieraMapper {

    public MetaFinanciera toEntity(MetaFinancieraRequest metaFinancieraRequest, UUID usuarioId, String descripcion, EstadoMetaFinanciera estado){

        return MetaFinanciera.builder()
            .usuarioId(usuarioId)
            .nombre(metaFinancieraRequest.getNombre())
            .descripcion(descripcion)
            .montoObjetivo(metaFinancieraRequest.getMontoObjetivo())
            .fechaObjetivo(metaFinancieraRequest.getFechaObjetivo())
            .estado(estado)
            .build();
    }

    public MetaFinancieraResponse toResponse(MetaFinanciera meta, BigDecimal totalAportado) {

        BigDecimal porcentaje = totalAportado
                .multiply(BigDecimal.valueOf(100))
                .divide(meta.getMontoObjetivo(), 2, RoundingMode.HALF_UP);

        return new MetaFinancieraResponse(
                meta.getId(),
                meta.getNombre(),
                meta.getDescripcion(),
                meta.getMontoObjetivo(),
                totalAportado,
                porcentaje,
                meta.getFechaObjetivo(),
                meta.getEstado(),
                meta.getFechaCreacion(),
                meta.getFechaActualizacion()
        );
    }
}