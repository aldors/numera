package com.aldo.planning_service.service.interfaces;

import java.util.List;
import java.util.UUID;

import com.aldo.planning_service.dto.aportacion.ActualizarAportacionRequest;
import com.aldo.planning_service.dto.aportacion.AportacionRequest;
import com.aldo.planning_service.dto.aportacion.AportacionResponse;

public interface AportacionService {
    
    AportacionResponse crear(UUID metaId, AportacionRequest request);
    List<AportacionResponse> listar(UUID metaId);
    AportacionResponse buscarPorId(UUID metaId, UUID aportacionId);
    AportacionResponse actualizar(UUID metaId, UUID aportacionId, ActualizarAportacionRequest request);
    void eliminar(UUID metaId, UUID aportacionId);
}
