package es.iesjuanbosco.incidenciasspring.service;

import es.iesjuanbosco.incidenciasspring.entity.Incidencia;
import es.iesjuanbosco.incidenciasspring.repository.IncidenciaRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class IncidenciaService {

    private final IncidenciaRepository incidenciaRepository;

    public IncidenciaService(IncidenciaRepository incidenciaRepository) {
        this.incidenciaRepository = incidenciaRepository;
    }

    public List<Incidencia> findAll() {
        return incidenciaRepository.findAll();
    }

    public Optional<Incidencia> findById(Long id) {
        return incidenciaRepository.findById(id);
    }

    public Incidencia create(Incidencia incidencia) {
        incidencia.setId(null);
        return incidenciaRepository.save(incidencia);
    }

    public Optional<Incidencia> update(Long id, Incidencia incidencia) {
        if (!incidenciaRepository.existsById(id)) return Optional.empty();

        incidencia.setId(id);
        return Optional.of(incidenciaRepository.save(incidencia));

    }

    public boolean deleteById(Long id) {
        if (!incidenciaRepository.existsById(id)) return false;
        incidenciaRepository.deleteById(id);
        return true;
    }
}
