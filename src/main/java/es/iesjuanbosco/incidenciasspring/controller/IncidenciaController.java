package es.iesjuanbosco.incidenciasspring.controller;

import es.iesjuanbosco.incidenciasspring.entity.Incidencia;
import es.iesjuanbosco.incidenciasspring.repository.IncidenciaRepository;
import es.iesjuanbosco.incidenciasspring.service.IncidenciaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequiredArgsConstructor
@RequestMapping("/incidencias")
public class IncidenciaController {
    private final IncidenciaService incidenciaService;

    @GetMapping
    public List<Incidencia> findAll() {
        return incidenciaService.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Incidencia> findById(@PathVariable Long id) {
        return incidenciaService.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Incidencia incidencia) {
        return ResponseEntity.status(HttpStatus.CREATED).body(incidenciaService.create(incidencia));
    }


}
