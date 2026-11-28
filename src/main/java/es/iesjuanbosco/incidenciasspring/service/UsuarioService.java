package es.iesjuanbosco.incidenciasspring.service;

import es.iesjuanbosco.incidenciasspring.dto.RegisterRequest;
import es.iesjuanbosco.incidenciasspring.dto.UsuarioResponse;
import es.iesjuanbosco.incidenciasspring.entity.Usuario;
import es.iesjuanbosco.incidenciasspring.exception.NombreUsuarioRepetidoException;
import es.iesjuanbosco.incidenciasspring.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RequiredArgsConstructor
@Service
public class UsuarioService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserDetails loadUserByUsername(String nombreUsuario) {
        return usuarioRepository.findByNombreUsuarioIgnoreCase(nombreUsuario)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado."));
    }

    public UsuarioResponse register(RegisterRequest registerRequest) {
        if (usuarioRepository.existsByNombreUsuarioIgnoreCase(registerRequest.nombreUsuario())) {
            throw new NombreUsuarioRepetidoException();
        }
        Usuario usuario = Usuario.builder()
                .nombreUsuario(registerRequest.nombreUsuario())
                .password(passwordEncoder.encode(registerRequest.password()))
                .fechaNacimiento(registerRequest.fechaNacimiento())
                .rol(Usuario.RolUsuario.USER) // Asignar el rol de usuario por defecto
                .activo(true)
                .build();
        usuarioRepository.saveAndFlush(usuario);
        return respuesta(usuario);
    }

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream().map(this::respuesta).toList();
    }

    @Transactional
    public UsuarioResponse cambiarRol(String id, Usuario.RolUsuario rol) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        usuario.setRol(rol);
        return respuesta(usuario);
    }

    private UsuarioResponse respuesta(Usuario usuario) {
        return UsuarioResponse.builder()
                .id(usuario.getId())
                .nombreUsuario(usuario.getNombreUsuario())
                .rol(usuario.getRol())
                .build();
    }
}
