package com.aldo.planning_service.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aldo.planning_service.dto.metaFinanciera.ActualizarMetaFinancieraRequest;
import com.aldo.planning_service.dto.metaFinanciera.MetaFinancieraRequest;
import com.aldo.planning_service.dto.metaFinanciera.MetaFinancieraResponse;
import com.aldo.planning_service.enums.EstadoMetaFinanciera;
import com.aldo.planning_service.service.interfaces.MetaFinancieraService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/metas")
@RequiredArgsConstructor
public class MetaFinancieraController {

    private final MetaFinancieraService metaService;

    @PostMapping
    public ResponseEntity<MetaFinancieraResponse> crear(@Valid @RequestBody MetaFinancieraRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(metaService.crear(request));
    }

    @GetMapping
    public ResponseEntity<List<MetaFinancieraResponse>> listar(@RequestParam(required = false) EstadoMetaFinanciera estado) {

        if (estado != null) {
            return ResponseEntity.ok(metaService.listarPorEstado(estado));
        }

        return ResponseEntity.ok(metaService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<MetaFinancieraResponse> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(metaService.buscarPorId(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MetaFinancieraResponse> actualizar(@PathVariable UUID id, @Valid @RequestBody ActualizarMetaFinancieraRequest request) {
        return ResponseEntity.ok(metaService.actualizar(id, request));
    }

    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<Void> cancelar(@PathVariable UUID id) {

        metaService.cancelar(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID id) {

        metaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
