package es.iesjuanbosco.incidenciasspring.service;

import es.iesjuanbosco.incidenciasspring.dto.Credenciales;
import es.iesjuanbosco.incidenciasspring.dto.UsuarioResponse;
import es.iesjuanbosco.incidenciasspring.entity.Usuario;
import es.iesjuanbosco.incidenciasspring.exception.NombreUsuarioRepetidoException;
import es.iesjuanbosco.incidenciasspring.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;

@RequiredArgsConstructor
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioResponse register(Credenciales credenciales) {
        if (usuarioRepository.existsByNombreUsuarioIgnoreCase(credenciales.nombreUsuario())) {
            throw new NombreUsuarioRepetidoException();
        }
        Usuario usuario = Usuario.builder()
                .nombreUsuario(credenciales.nombreUsuario())
                .password(passwordEncoder.encode(credenciales.password()))
                .rol(Usuario.RolUsuario.USER) // Asignar el rol de usuario por defecto
                .activo(true)
                .build();
        usuarioRepository.saveAndFlush(usuario);

        return UsuarioResponse.builder()
                .id(usuario.getId())
                .nombreUsuario(usuario.getNombreUsuario())
                .build();
    }
}
