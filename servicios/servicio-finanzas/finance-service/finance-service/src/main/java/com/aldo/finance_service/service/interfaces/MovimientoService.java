package com.aldo.finance_service.service.interfaces;

import java.util.List;
import java.util.UUID;

import com.aldo.finance_service.dto.movimiento.MovimientoRequest;
import com.aldo.finance_service.dto.movimiento.MovimientoResponse;

public interface MovimientoService {

    MovimientoResponse crear(MovimientoRequest request);
    List<MovimientoResponse> listar();
    MovimientoResponse obtener(UUID movimientoId);
    MovimientoResponse actualizar(UUID movimientoId, MovimientoRequest request);
    void eliminar(UUID movimientoId);
}
