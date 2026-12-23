package com.aldo.finance_service.dto.categoria;

import java.util.UUID;

import com.aldo.finance_service.enums.TipoCategoria;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CategoriaResponse {

    private UUID id;
    private String nombre;
    private TipoCategoria tipo;
    private boolean predeterminada;
}