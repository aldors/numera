package com.aldo.planning_service.service.interfaces;

import java.util.List;
import java.util.UUID;

import com.aldo.planning_service.dto.presupuesto.ActualizarPresupuestoRequest;
import com.aldo.planning_service.dto.presupuesto.PresupuestoRequest;
import com.aldo.planning_service.dto.presupuesto.PresupuestoResponse;

public interface PresupuestoService {

    public PresupuestoResponse crear(PresupuestoRequest request);
    public List<PresupuestoResponse> listar();
    public PresupuestoResponse buscarPorId(UUID id);
    public PresupuestoResponse actualizar(UUID id, ActualizarPresupuestoRequest request);
    public void eliminar(UUID id);
}