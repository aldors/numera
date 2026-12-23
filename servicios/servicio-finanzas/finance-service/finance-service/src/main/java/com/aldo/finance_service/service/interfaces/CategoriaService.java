package com.aldo.finance_service.service.interfaces;

import java.util.List;
import java.util.UUID;

import com.aldo.finance_service.dto.categoria.CategoriaResponse;
import com.aldo.finance_service.dto.categoria.CategoriaRequest;
import com.aldo.finance_service.dto.categoria.ActualizarCategoriaRequest;

public interface CategoriaService {

    CategoriaResponse crear(CategoriaRequest request);
    List<CategoriaResponse> listar();
    CategoriaResponse obtenerPorId(UUID categoriaId);
    CategoriaResponse actualizar(UUID categoriaId, ActualizarCategoriaRequest request);
    void eliminar(UUID categoriaId);
}