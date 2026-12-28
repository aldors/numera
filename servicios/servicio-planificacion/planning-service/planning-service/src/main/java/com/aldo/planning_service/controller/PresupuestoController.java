package com.aldo.planning_service.controller;

import com.aldo.planning_service.dto.presupuesto.ActualizarPresupuestoRequest;
import com.aldo.planning_service.dto.presupuesto.PresupuestoRequest;
import com.aldo.planning_service.dto.presupuesto.PresupuestoResponse;
import com.aldo.planning_service.service.interfaces.PresupuestoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/presupuestos")
@RequiredArgsConstructor
public class PresupuestoController {

    private final PresupuestoService presupuestoService;

    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public ResponseEntity<PresupuestoResponse> crear( @Valid @RequestBody PresupuestoRequest Presupuestorequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(presupuestoService.crear(Presupuestorequest));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public ResponseEntity<List<PresupuestoResponse>> listar() {
        return ResponseEntity.ok(presupuestoService.listar());
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public ResponseEntity<PresupuestoResponse> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(presupuestoService.buscarPorId(id));
    }

    @PreAuthorize("isAuthenticated()")
    @PutMapping("/{id}")
    public ResponseEntity<PresupuestoResponse> actualizar(@PathVariable UUID id, @Valid @RequestBody ActualizarPresupuestoRequest ActualizarPresupuestorequest) {
        return ResponseEntity.ok(presupuestoService.actualizar(id, ActualizarPresupuestorequest));
    }

    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID id) {
        
        presupuestoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

}
