package pe.edu.senati.citas_cliente_api.cliente.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.senati.citas_cliente_api.cliente.dto.ClienteActualizarRequest;
import pe.edu.senati.citas_cliente_api.cliente.dto.ClienteResponse;
import pe.edu.senati.citas_cliente_api.cliente.entity.Cliente;
import pe.edu.senati.citas_cliente_api.cliente.repository.ClienteRepository;
import pe.edu.senati.citas_cliente_api.seguridad.SesionActual;

/** Reglas de negocio para consultar y actualizar el perfil del cliente. */
@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    /** Devuelve el perfil del cliente por su ID. */
    public ClienteResponse obtenerPorId(Long id) {
        SesionActual.exigirPropio("clienteId", id);
        Cliente cliente = buscarCliente(id);
        return aResponse(cliente);
    }

    /** Actualiza nombres, apellidos, teléfono y correo sin modificar DNI ni fecha de nacimiento. */
    @Transactional
    public ClienteResponse actualizar(Long id, ClienteActualizarRequest request) {
        SesionActual.exigirPropio("clienteId", id);
        Cliente cliente = buscarCliente(id);
        cliente.setNombres(request.nombres().trim());
        cliente.setApellidos(request.apellidos().trim());
        String telefonoLimpio = (request.telefono() == null || request.telefono().isBlank())
                ? null
                : request.telefono().trim();
        cliente.setTelefono(telefonoLimpio);
        cliente.setCorreo(request.correo().trim().toLowerCase());
        cliente = clienteRepository.save(cliente);
        return aResponse(cliente);
    }

    private Cliente buscarCliente(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
    }

    private ClienteResponse aResponse(Cliente c) {
        return new ClienteResponse(
                c.getId(),
                c.getUsuarioId(),
                c.getNombres(),
                c.getApellidos(),
                c.getDni(),
                c.getFechaNacimiento(),
                c.getTelefono(),
                c.getCorreo());
    }
}
