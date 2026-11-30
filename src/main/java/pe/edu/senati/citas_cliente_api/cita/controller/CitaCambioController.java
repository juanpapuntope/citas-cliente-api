package pe.edu.senati.citas_cliente_api.cita.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.senati.citas_cliente_api.cita.dto.CancelarCitaRequest;
import pe.edu.senati.citas_cliente_api.cita.dto.CitaCambioResponse;
import pe.edu.senati.citas_cliente_api.cita.dto.ReprogramarCitaRequest;
import pe.edu.senati.citas_cliente_api.cita.dto.ValorarCitaRequest;
import pe.edu.senati.citas_cliente_api.cita.service.CitaCambioService;

/** Rutas HTTP para cancelar, reprogramar y valorar citas del cliente. */
@RestController
@RequestMapping("/api/citas")
public class CitaCambioController {

    private final CitaCambioService citaCambioService;

    public CitaCambioController(CitaCambioService citaCambioService) {
        this.citaCambioService = citaCambioService;
    }

    @PatchMapping("/{id}/cancelar")
    public CitaCambioResponse cancelar(
            @PathVariable Long id,
            @Valid @RequestBody CancelarCitaRequest request) {
        return citaCambioService.cancelar(id, request);
    }

    @PatchMapping("/{id}/reprogramar")
    public CitaCambioResponse reprogramar(
            @PathVariable Long id,
            @Valid @RequestBody ReprogramarCitaRequest request) {
        return citaCambioService.reprogramar(id, request);
    }

    @PatchMapping("/{id}/valorar")
    public CitaCambioResponse valorar(
            @PathVariable Long id,
            @Valid @RequestBody ValorarCitaRequest request) {
        return citaCambioService.valorar(id, request);
    }
}
