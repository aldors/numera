package com.aldo.finance_service.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aldo.finance_service.dto.CuentaResponse;
import com.aldo.finance_service.dto.ActualizarCuentaRequest;
import com.aldo.finance_service.dto.CrearCuentaRequest;
import com.aldo.finance_service.service.interfaces.CuentaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/cuentas")
@RequiredArgsConstructor
public class CuentaController {

    private final CuentaService cuentaService;

    @PostMapping
    public ResponseEntity<CuentaResponse> crear(@Valid @RequestBody CrearCuentaRequest request) {
        CuentaResponse respuesta = cuentaService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }

    @GetMapping
    public ResponseEntity<List<CuentaResponse>> listar() {
        return ResponseEntity.ok(cuentaService.listar());
    }

    @GetMapping("/{cuentaId}")
    public ResponseEntity<CuentaResponse> obtener(@PathVariable UUID cuentaId) {
        return ResponseEntity.ok(cuentaService.obtener(cuentaId));
    }

    @PutMapping("/{cuentaId}")
    public ResponseEntity<CuentaResponse> actualizar(@PathVariable UUID cuentaId, @Valid @RequestBody ActualizarCuentaRequest request) {
        return ResponseEntity.ok(cuentaService.actualizar(cuentaId, request));
    }

    @DeleteMapping("/{cuentaId}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID cuentaId) {
        cuentaService.eliminar(cuentaId);
        return ResponseEntity.noContent().build();
    }
}