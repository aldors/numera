package com.aldo.planning_service.controller;

import com.aldo.planning_service.dto.historial.HistorialCambioResponse;
import com.aldo.planning_service.enums.TipoEntidadHistorial;
import com.aldo.planning_service.service.interfaces.HistorialCambioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/historial")
@RequiredArgsConstructor
public class HistorialCambioController {

    private final HistorialCambioService historialCambioService;

    @GetMapping
    public ResponseEntity<List<HistorialCambioResponse>> listar() {
        return ResponseEntity.ok(historialCambioService.listar());
    }

    @GetMapping("/{entidad}/{entidadId}")
    public ResponseEntity<List<HistorialCambioResponse>> listarPorEntidad(@PathVariable TipoEntidadHistorial entidad, @PathVariable UUID entidadId) {
        return ResponseEntity.ok(historialCambioService.listarPorEntidad(entidad, entidadId));
    }
}
