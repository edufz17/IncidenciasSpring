package es.iesjuanbosco.incidenciasspring.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record Credenciales(
        @NotBlank @Size(max = 255) String nombreUsuario,
        @NotBlank String password
) {
}