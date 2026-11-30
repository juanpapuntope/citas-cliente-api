package pe.edu.senati.citas_cliente_api.nombres.service;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Servicio;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Terapista;
import pe.edu.senati.citas_cliente_api.catalogo.repository.ServicioRepository;
import pe.edu.senati.citas_cliente_api.catalogo.repository.TerapistaRepository;
import pe.edu.senati.citas_cliente_api.nombres.dto.NombresResponse;

/** Devuelve mapas id -> nombre para mostrar etiquetas legibles en el cliente. */
@Service
public class NombresService {

    private final TerapistaRepository terapistaRepository;
    private final ServicioRepository servicioRepository;

    public NombresService(
            TerapistaRepository terapistaRepository,
            ServicioRepository servicioRepository) {
        this.terapistaRepository = terapistaRepository;
        this.servicioRepository = servicioRepository;
    }

    public NombresResponse obtenerNombres() {
        Map<Long, String> terapistas = new LinkedHashMap<>();
        for (Terapista t : terapistaRepository.findAll(Sort.by("id"))) {
            terapistas.put(t.getId(), t.getNombres() + " " + t.getApellidos());
        }

        Map<Long, String> servicios = new LinkedHashMap<>();
        for (Servicio s : servicioRepository.findAll(Sort.by("id"))) {
            servicios.put(s.getId(), s.getTitulo());
        }

        return new NombresResponse(terapistas, servicios);
    }
}
