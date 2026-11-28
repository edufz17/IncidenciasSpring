package es.iesjuanbosco.incidenciasspring.repository;

import es.iesjuanbosco.incidenciasspring.entity.Incidencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IncidenciaRepository extends JpaRepository<Incidencia, Long> {
    List<Incidencia> findByUsuario_Id(String usuarioId);
    Optional<Incidencia> findByIdAndUsuario_Id(Long id, String usuarioId);
}
