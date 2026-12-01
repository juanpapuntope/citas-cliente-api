package pe.edu.senati.citas_cliente_api.auth.service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.senati.citas_cliente_api.auth.dto.LoginRequest;
import pe.edu.senati.citas_cliente_api.auth.dto.RegistroRequest;
import pe.edu.senati.citas_cliente_api.auth.dto.SesionResponse;
import pe.edu.senati.citas_cliente_api.auth.entity.Rol;
import pe.edu.senati.citas_cliente_api.auth.entity.Usuario;
import pe.edu.senati.citas_cliente_api.auth.repository.RolRepository;
import pe.edu.senati.citas_cliente_api.auth.repository.UsuarioRepository;
import pe.edu.senati.citas_cliente_api.cliente.entity.Cliente;
import pe.edu.senati.citas_cliente_api.cliente.repository.ClienteRepository;
import pe.edu.senati.citas_cliente_api.seguridad.JwtService;

/** Reglas de negocio para autenticación y registro de clientes. */
@Service
public class AuthService {

    private static final String ROL_CLIENTE = "CLIENTE";

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final ClienteRepository clienteRepository;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            ClienteRepository clienteRepository,
            PasswordEncoder encoder,
            JwtService jwt) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.clienteRepository = clienteRepository;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    /** Valida credenciales con BCrypt, estado activo, rol CLIENTE y perfil en clientes. */
    public SesionResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        Usuario usuario = usuarioRepository.findByEmail(email)
                .filter(u -> encoder.matches(request.password(), u.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El usuario está inactivo");
        }

        Rol rol = rolRepository.findById(usuario.getRolId())
                .filter(r -> ROL_CLIENTE.equals(r.getNombre()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Esta API es solo para clientes (rol: CLIENTE)"));

        Cliente cliente = clienteRepository.findByUsuarioId(usuario.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "La cuenta aún no tiene datos de cliente"));

        return construirSesion(usuario, rol.getNombre(), cliente);
    }

    /** Crea una cuenta CLIENTE nueva o la vincula a un cliente registrado previamente en recepción. */
    @Transactional
    public SesionResponse registrar(RegistroRequest request) {
        String email = request.email().trim().toLowerCase();
        String dni = request.dni().trim();

        if (usuarioRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }

        Optional<Cliente> existenteOpt = clienteRepository.findByDni(dni);
        if (existenteOpt.isPresent()) {
            Cliente existente = existenteOpt.get();
            if (existente.getUsuarioId() != null) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "El DNI ya tiene una cuenta, inicie sesión");
            }
            if (!existente.getFechaNacimiento().equals(request.fechaNacimiento())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "El DNI ya está registrado y la fecha de nacimiento no coincide");
            }
        }

        Rol rolCliente = rolRepository.findByNombre(ROL_CLIENTE)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "No existe el rol CLIENTE"));

        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setPassword(encoder.encode(request.password()));
        usuario.setRolId(rolCliente.getId());
        usuario.setActivo(true);
        usuario.setCreadoEn(LocalDateTime.now());
        usuario = usuarioRepository.save(usuario);

        String telefonoLimpio = (request.telefono() == null || request.telefono().isBlank())
                ? null
                : request.telefono().trim();

        Cliente cliente = existenteOpt.orElseGet(Cliente::new);
        cliente.setUsuarioId(usuario.getId());
        cliente.setNombres(request.nombres().trim());
        cliente.setApellidos(request.apellidos().trim());
        if (cliente.getId() == null) {
            cliente.setDni(dni);
            cliente.setFechaNacimiento(request.fechaNacimiento());
            cliente.setTelefono(telefonoLimpio);
        } else if (telefonoLimpio != null) {
            cliente.setTelefono(telefonoLimpio);
        }
        cliente.setCorreo(email);
        cliente = clienteRepository.save(cliente);

        return construirSesion(usuario, rolCliente.getNombre(), cliente);
    }

    private SesionResponse construirSesion(Usuario usuario, String rolNombre, Cliente cliente) {
        String nombreCompleto = cliente.getNombres() + " " + cliente.getApellidos();
        String token = jwt.generar(
                usuario.getEmail(),
                Map.of(
                        "usuarioId", usuario.getId(),
                        "rol", rolNombre,
                        "clienteId", cliente.getId()));
        return new SesionResponse(
                usuario.getId(),
                usuario.getEmail(),
                rolNombre,
                cliente.getId(),
                nombreCompleto,
                token,
                jwt.getMinutos());
    }
}
