package com.aldo.planning_service.service.interfaces;

import java.util.List;
import java.util.UUID;

import com.aldo.planning_service.dto.metaFinanciera.ActualizarMetaFinancieraRequest;
import com.aldo.planning_service.dto.metaFinanciera.MetaFinancieraRequest;
import com.aldo.planning_service.dto.metaFinanciera.MetaFinancieraResponse;
import com.aldo.planning_service.enums.EstadoMetaFinanciera;

public interface MetaFinancieraService {
    
    MetaFinancieraResponse crear(MetaFinancieraRequest request);
    List<MetaFinancieraResponse> listar();
    List<MetaFinancieraResponse> listarPorEstado(EstadoMetaFinanciera estado);
    MetaFinancieraResponse buscarPorId(UUID id);
    MetaFinancieraResponse actualizar(UUID id, ActualizarMetaFinancieraRequest request);
    void cancelar(UUID id);
    void eliminar(UUID id);
}
