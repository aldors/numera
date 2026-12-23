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

import com.aldo.finance_service.dto.categoria.ActualizarCategoriaRequest;
import com.aldo.finance_service.dto.categoria.CategoriaResponse;
import com.aldo.finance_service.dto.categoria.CategoriaRequest;
import com.aldo.finance_service.service.interfaces.CategoriaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/categorias")
@RequiredArgsConstructor
public class CategoriaController {

    private final CategoriaService categoriaService;

    @PostMapping
    public ResponseEntity<CategoriaResponse> crear(@Valid @RequestBody CategoriaRequest request) {

        CategoriaResponse respuesta = categoriaService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }

    @GetMapping
    public ResponseEntity<List<CategoriaResponse>> listar() {
        return ResponseEntity.ok(categoriaService.listar());
    }

    @GetMapping("/{categoriaId}")
    public ResponseEntity<CategoriaResponse> obtenerPorId(@PathVariable UUID categoriaId) {
        return ResponseEntity.ok(categoriaService.obtenerPorId(categoriaId));
    }

    @PutMapping("/{categoriaId}")
    public ResponseEntity<CategoriaResponse> actualizar(@PathVariable UUID categoriaId, @Valid @RequestBody ActualizarCategoriaRequest request) {
        return ResponseEntity.ok(categoriaService.actualizar(categoriaId, request));
    }

    @DeleteMapping("/{categoriaId}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID categoriaId) {

        categoriaService.eliminar(categoriaId);
        return ResponseEntity.noContent().build();
    }
}