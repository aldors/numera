package com.aldo.finance_service.service.interfaces;

import java.util.List;
import java.util.UUID;

import com.aldo.finance_service.dto.ActualizarCuentaRequest;
import com.aldo.finance_service.dto.CrearCuentaRequest;
import com.aldo.finance_service.dto.CuentaResponse;

public interface CuentaService {
    
    public CuentaResponse crear(CrearCuentaRequest request);
    public List<CuentaResponse> listar();
    public CuentaResponse obtener(UUID cuentaId);
    public CuentaResponse actualizar(UUID cuentaId, ActualizarCuentaRequest request);
    public void eliminar(UUID cuentaId);
}
