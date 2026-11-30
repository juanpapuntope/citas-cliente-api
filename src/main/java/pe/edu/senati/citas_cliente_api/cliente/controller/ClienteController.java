package pe.edu.senati.citas_cliente_api.cliente.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.senati.citas_cliente_api.cliente.dto.ClienteActualizarRequest;
import pe.edu.senati.citas_cliente_api.cliente.dto.ClienteResponse;
import pe.edu.senati.citas_cliente_api.cliente.service.ClienteService;

/** Rutas HTTP para consultar y editar el perfil del cliente. */
@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping("/{id}")
    public ClienteResponse obtenerPorId(@PathVariable Long id) {
        return clienteService.obtenerPorId(id);
    }

    @PutMapping("/{id}")
    public ClienteResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ClienteActualizarRequest request) {
        return clienteService.actualizar(id, request);
    }
}
