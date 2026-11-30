package pe.edu.senati.citas_cliente_api.catalogo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Terapista;

public interface TerapistaRepository extends JpaRepository<Terapista, Long> {
}
