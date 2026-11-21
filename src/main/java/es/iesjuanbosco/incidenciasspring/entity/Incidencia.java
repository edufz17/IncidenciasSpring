package es.iesjuanbosco.incidenciasspring.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Incidencia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private EstadoAveria estadoAveria;

    @Column(nullable = false)
    private String titulo;

    @Column(length = 200)
    private String descripcion;

    @ManyToOne
    private Usuario usuario;

    private LocalDateTime fechaCreacion;


    public enum EstadoAveria {
        ABIERTA,
        EN_PROCESO,
        RESUELTA
    }

    @PrePersist
    protected void onCreate() {
        this.fechaCreacion = LocalDateTime.now();

    }
}



