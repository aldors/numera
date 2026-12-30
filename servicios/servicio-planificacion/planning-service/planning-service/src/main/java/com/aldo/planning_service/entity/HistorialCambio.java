package com.aldo.planning_service.entity;

import com.aldo.planning_service.enums.TipoEntidadHistorial;
import com.aldo.planning_service.enums.TipoOperacionHistorial;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "historial_cambios")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HistorialCambio {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoEntidadHistorial entidad;

    @Column(name = "entidad_id", nullable = false)
    private UUID entidadId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoOperacionHistorial operacion;

    @Column(name = "datos_anteriores", columnDefinition = "json")
    private String datosAnteriores;

    @Column(name = "nuevos", columnDefinition = "json")
    private String datosNuevos;

    @Column(name = "fecha_cambio", nullable = false, updatable = false)
    private Instant fechaCambio;

    @PrePersist
    protected void prePersist() {
        fechaCambio = Instant.now();
    }
}