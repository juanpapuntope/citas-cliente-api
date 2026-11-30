package pe.edu.senati.citas_cliente_api.nombres.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.senati.citas_cliente_api.nombres.dto.NombresResponse;
import pe.edu.senati.citas_cliente_api.nombres.service.NombresService;

/** Ruta HTTP para obtener el diccionario de nombres de terapistas y servicios. */
@RestController
@RequestMapping("/api/nombres")
public class NombresController {

    private final NombresService nombresService;

    public NombresController(NombresService nombresService) {
        this.nombresService = nombresService;
    }

    @GetMapping
    public NombresResponse obtenerNombres() {
        return nombresService.obtenerNombres();
    }
}
