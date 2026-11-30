package pe.edu.senati.citas_cliente_api.catalogo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Servicio;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {
}
