package pe.edu.senati.citas_cliente_api.cita.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.senati.citas_cliente_api.cita.dto.CitaCrearRequest;
import pe.edu.senati.citas_cliente_api.cita.dto.CitaResponse;
import pe.edu.senati.citas_cliente_api.cita.service.CitaService;

/** Rutas HTTP para reservar y consultar citas de clientes. */
@RestController
@RequestMapping("/api")
public class CitaController {

    private final CitaService citaService;

    public CitaController(CitaService citaService) {
        this.citaService = citaService;
    }

    @PostMapping("/citas")
    @ResponseStatus(HttpStatus.CREATED)
    public CitaResponse crear(@Valid @RequestBody CitaCrearRequest request) {
        return citaService.crear(request);
    }

    @GetMapping("/citas/{id}")
    public CitaResponse obtenerPorId(@PathVariable Long id) {
        return citaService.obtenerPorId(id);
    }

    @GetMapping("/clientes/{id}/citas")
    public List<CitaResponse> listarPorCliente(
            @PathVariable Long id,
            @RequestParam(required = false) String estado) {
        return citaService.listarPorCliente(id, estado);
    }

    @GetMapping("/clientes/{id}/citas/proximas")
    public List<CitaResponse> listarProximasPorCliente(@PathVariable Long id) {
        return citaService.listarProximasPorCliente(id);
    }
}