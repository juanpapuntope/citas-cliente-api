package pe.edu.senati.citas_cliente_api.catalogo.controller;

import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.senati.citas_cliente_api.catalogo.dto.DisponibilidadResponse;
import pe.edu.senati.citas_cliente_api.catalogo.dto.ServicioResponse;
import pe.edu.senati.citas_cliente_api.catalogo.dto.TerapistaCatalogoResponse;
import pe.edu.senati.citas_cliente_api.catalogo.service.CatalogoService;

/** Rutas HTTP para consultar el catálogo de servicios, terapistas y disponibilidad de horas. */
@RestController
@RequestMapping("/api")
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping("/catalogo/servicios")
    public List<ServicioResponse> listarServicios() {
        return catalogoService.listarServiciosActivos();
    }

    @GetMapping("/catalogo/servicios/{id}/terapistas")
    public List<TerapistaCatalogoResponse> listarTerapistasPorServicio(@PathVariable Long id) {
        return catalogoService.listarTerapistasPorServicio(id);
    }

    @GetMapping("/disponibilidad")
    public DisponibilidadResponse consultarDisponibilidad(
            @RequestParam Long terapistaId,
            @RequestParam Long servicioId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return catalogoService.consultarDisponibilidad(terapistaId, servicioId, fecha);
    }
}
