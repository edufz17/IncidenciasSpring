package es.iesjuanbosco.incidenciasspring.service;

import es.iesjuanbosco.incidenciasspring.dto.CrearIncidencia;
import es.iesjuanbosco.incidenciasspring.dto.IncidenciaResponse;
import es.iesjuanbosco.incidenciasspring.entity.Incidencia;
import es.iesjuanbosco.incidenciasspring.entity.Usuario;
import es.iesjuanbosco.incidenciasspring.repository.IncidenciaRepository;
import es.iesjuanbosco.incidenciasspring.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class IncidenciaService {
    private final IncidenciaRepository incidenciaRepository;
    private final UsuarioRepository usuarioRepository;

    private boolean puedeConsultarTodas(Authentication auth) {
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .anyMatch(rol -> rol.equals("ROLE_TECNICO") || rol.equals("ROLE_ADMIN"));
    }

    @Transactional(readOnly = true)
    public List<IncidenciaResponse> listar(Authentication auth) {
        List<Incidencia> incidencias = puedeConsultarTodas(auth)
                ? incidenciaRepository.findAll()
                : incidenciaRepository.findByUsuario_Id(auth.getName());
        return incidencias.stream().map(IncidenciaResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public IncidenciaResponse consultar(Long id, Authentication auth) {
        Optional<Incidencia> incidencia = puedeConsultarTodas(auth)
                ? incidenciaRepository.findById(id)
                : incidenciaRepository.findByIdAndUsuario_Id(id, auth.getName());
        return incidencia.map(IncidenciaResponse::desde)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public IncidenciaResponse crear(CrearIncidencia datos, Authentication auth) {
        Usuario autor = usuarioRepository.findById(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Incidencia incidencia = Incidencia.builder()
                .titulo(datos.titulo())
                .descripcion(datos.descripcion())
                .usuario(autor)
                .estadoAveria(Incidencia.EstadoAveria.ABIERTA)
                .build();
        return IncidenciaResponse.desde(incidenciaRepository.save(incidencia));
    }

    @Transactional
    public IncidenciaResponse cambiarEstado(Long id, Incidencia.EstadoAveria estado) {
        Incidencia incidencia = buscarIncidencia(id);
        incidencia.setEstadoAveria(estado);
        return IncidenciaResponse.desde(incidencia);
    }

    @Transactional
    public void eliminar(Long id) {
        incidenciaRepository.delete(buscarIncidencia(id));
    }

    private Incidencia buscarIncidencia(Long id) {
        return incidenciaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }


}
