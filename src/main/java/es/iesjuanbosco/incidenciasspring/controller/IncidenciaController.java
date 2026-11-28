package es.iesjuanbosco.incidenciasspring.controller;

import es.iesjuanbosco.incidenciasspring.dto.CrearIncidencia;
import es.iesjuanbosco.incidenciasspring.dto.IncidenciaResponse;
import es.iesjuanbosco.incidenciasspring.entity.Incidencia;
import es.iesjuanbosco.incidenciasspring.service.IncidenciaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/incidencias")
public class IncidenciaController {
    private final IncidenciaService incidenciaService;

    @GetMapping
    public List<IncidenciaResponse> listar(Authentication auth) {
        return incidenciaService.listar(auth);
    }

    @GetMapping("/{id}")
    public IncidenciaResponse consultar(@PathVariable Long id, Authentication auth) {
        return incidenciaService.consultar(id, auth);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IncidenciaResponse crear(@Valid @RequestBody CrearIncidencia datos, Authentication auth) {
        return incidenciaService.crear(datos, auth);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
    public IncidenciaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody Incidencia.EstadoAveria estadoAveria) {
        return incidenciaService.cambiarEstado(id, estadoAveria);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        incidenciaService.eliminar(id);
    }
}
