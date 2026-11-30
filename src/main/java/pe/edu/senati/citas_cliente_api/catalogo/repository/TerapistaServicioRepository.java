package pe.edu.senati.citas_cliente_api.catalogo.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.senati.citas_cliente_api.catalogo.entity.TerapistaServicio;

public interface TerapistaServicioRepository extends JpaRepository<TerapistaServicio, Long> {

    List<TerapistaServicio> findByServicioId(Long servicioId);

    boolean existsByTerapistaIdAndServicioId(Long terapistaId, Long servicioId);
}

