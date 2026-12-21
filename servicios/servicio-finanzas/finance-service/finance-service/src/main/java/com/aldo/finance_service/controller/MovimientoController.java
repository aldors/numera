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

import com.aldo.finance_service.dto.movimiento.MovimientoRequest;
import com.aldo.finance_service.dto.movimiento.MovimientoResponse;
import com.aldo.finance_service.service.interfaces.MovimientoService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/movimientos")
@RequiredArgsConstructor
public class MovimientoController {

    private final MovimientoService movimientoService;

    @PostMapping
    public ResponseEntity<MovimientoResponse> crear(@Valid @RequestBody MovimientoRequest request) {

        MovimientoResponse respuesta = movimientoService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }

    @GetMapping
    public ResponseEntity<List<MovimientoResponse>> listar() {
        return ResponseEntity.ok(movimientoService.listar());
    }

    @GetMapping("/{movimientoId}")
    public ResponseEntity<MovimientoResponse> obtener(@PathVariable UUID movimientoId) {
        return ResponseEntity.ok(movimientoService.obtener(movimientoId));
    }

    @PutMapping("/{movimientoId}")
    public ResponseEntity<MovimientoResponse> actualizar(@PathVariable UUID movimientoId, @Valid @RequestBody MovimientoRequest request) {
        return ResponseEntity.ok(movimientoService.actualizar(movimientoId, request));
    }

    @DeleteMapping("/{movimientoId}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID movimientoId) {
        
        movimientoService.eliminar(movimientoId);
        return ResponseEntity.noContent().build();
    }

}
