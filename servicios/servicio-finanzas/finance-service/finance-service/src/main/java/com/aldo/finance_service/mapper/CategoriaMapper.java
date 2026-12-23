package com.aldo.finance_service.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.aldo.finance_service.dto.categoria.CategoriaResponse;
import com.aldo.finance_service.entity.Categoria;

@Component
public class CategoriaMapper {

    public CategoriaResponse toResponse(Categoria categoria) {

        return CategoriaResponse.builder()
            .id(categoria.getId())
            .nombre(categoria.getNombre())
            .tipo(categoria.getTipo())
            .predeterminada(categoria.isPredeterminada())
            .build();
    }

    public List<CategoriaResponse> toResponseList(List<Categoria> categorias) {

        return categorias.stream()
            .map(this::toResponse)
            .toList();
    }
}