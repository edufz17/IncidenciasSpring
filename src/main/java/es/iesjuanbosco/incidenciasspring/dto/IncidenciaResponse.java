package es.iesjuanbosco.incidenciasspring.dto;

import es.iesjuanbosco.incidenciasspring.entity.Incidencia;
import es.iesjuanbosco.incidenciasspring.entity.Usuario;

import java.time.LocalDateTime;

public record IncidenciaResponse(
        Long id, String titulo, String descripcion, Incidencia.EstadoAveria estadoAveria,
        LocalDateTime fechaCreacion, String autorId, String autorNombre
) {
    public static IncidenciaResponse desde(Incidencia incidencia) {
        Usuario autor = incidencia.getUsuario();
        return new IncidenciaResponse(
                incidencia.getId(), incidencia.getTitulo(), incidencia.getDescripcion(),
                incidencia.getEstadoAveria(), incidencia.getFechaCreacion(),
                autor == null ? null : autor.getId(),
                autor == null ? null : autor.getNombreUsuario());
    }
}
