package es.iesjuanbosco.incidenciasspring.controller;

import es.iesjuanbosco.incidenciasspring.dto.Credenciales;
import es.iesjuanbosco.incidenciasspring.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UsuarioService usuarioService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody Credenciales credenciales) {
        if (credenciales.password().getBytes(StandardCharsets.UTF_8).length < 72) {
            ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "La contraseña no es válida."));
        }
        usuarioService.register(credenciales);
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.register(credenciales));
    }

    
}
