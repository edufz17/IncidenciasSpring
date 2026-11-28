package es.iesjuanbosco.incidenciasspring.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CrearIncidencia(
        @NotBlank @Size(max = 255) String titulo,
        @NotBlank @Size(max = 200) String descripcion
) {}
