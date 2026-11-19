package es.iesjuanbosco.incidenciasspring.entity;

import jakarta.persistence.*;
import lombok.*;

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


    public enum EstadoAveria {
        ABIERTA,
        EN_PROCESO,
        RESUELTA
    }
}



