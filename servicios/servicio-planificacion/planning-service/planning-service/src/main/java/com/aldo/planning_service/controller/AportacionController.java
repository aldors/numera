package com.aldo.planning_service.controller;

import com.aldo.planning_service.dto.aportacion.ActualizarAportacionRequest;
import com.aldo.planning_service.dto.aportacion.AportacionResponse;
import com.aldo.planning_service.dto.aportacion.AportacionRequest;
import com.aldo.planning_service.service.interfaces.AportacionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/metas/{metaId}/aportaciones")
@RequiredArgsConstructor
public class AportacionController {

    private final AportacionService aportacionService;

    @PostMapping
    public ResponseEntity<AportacionResponse> crear(@PathVariable UUID metaId, @Valid @RequestBody AportacionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(aportacionService.crear(metaId, request));
    }

    @GetMapping
    public ResponseEntity<List<AportacionResponse>> listar(@PathVariable UUID metaId) {
        return ResponseEntity.ok(aportacionService.listar(metaId));
    }

    @GetMapping("/{aportacionId}")
    public ResponseEntity<AportacionResponse> buscarPorId(@PathVariable UUID metaId, @PathVariable UUID aportacionId) {
        return ResponseEntity.ok(aportacionService.buscarPorId(metaId, aportacionId));
    }

    @PutMapping("/{aportacionId}")
    public ResponseEntity<AportacionResponse> actualizar(@PathVariable UUID metaId, @PathVariable UUID aportacionId, @Valid @RequestBody ActualizarAportacionRequest request) {
        return ResponseEntity.ok(aportacionService.actualizar(metaId, aportacionId, request));
    }

    @DeleteMapping("/{aportacionId}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID metaId, @PathVariable UUID aportacionId) {

        aportacionService.eliminar(metaId, aportacionId);
        return ResponseEntity.noContent().build();
    }
}
