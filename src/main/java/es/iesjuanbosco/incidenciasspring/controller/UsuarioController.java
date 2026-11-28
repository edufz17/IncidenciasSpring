package es.iesjuanbosco.incidenciasspring.controller;

import es.iesjuanbosco.incidenciasspring.dto.UsuarioResponse;
import es.iesjuanbosco.incidenciasspring.entity.Usuario;
import es.iesjuanbosco.incidenciasspring.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/usuarios")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class UsuarioController {
    private final UsuarioService usuarioService;

    @GetMapping
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }
    
    @PatchMapping("/{id}/rol")
    public UsuarioResponse cambiarRol(
            @PathVariable String id,
            @RequestParam Usuario.RolUsuario rol) {
        return usuarioService.cambiarRol(id, rol);
    }
}
