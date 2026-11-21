package es.iesjuanbosco.incidenciasspring.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true)
    private String nombreUsuario;

    private RolUsuario rol;

    @Column(nullable = false)
    private String password;
    private Boolean activo;

    @JsonIgnore
    @OneToMany(mappedBy = "usuario")
    private List<Incidencia> incidencias;


    public enum RolUsuario {
        USER,
        TECNICO,
        ADMIN
    }
}