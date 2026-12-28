package com.aldo.planning_service.entity;

import com.aldo.planning_service.enums.EstadoMetaFinanciera;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "metas_financieras")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MetaFinanciera {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(nullable = false)
    private UUID usuarioId;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal montoObjetivo;

    private LocalDate fechaObjetivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoMetaFinanciera estado;

    @Column(nullable = false, updatable = false)
    private Instant fechaCreacion;

    @Column(nullable = false)
    private Instant fechaActualizacion;

    private Instant fechaEliminacion;

    @PrePersist
    protected void prePersist() {
        Instant ahora = Instant.now();
        fechaCreacion = ahora;
        fechaActualizacion = ahora;

        if (estado == null) {
            estado = EstadoMetaFinanciera.ACTIVA;
        }
    }

    @PreUpdate
    protected void preUpdate() {
        fechaActualizacion = Instant.now();
    }
}