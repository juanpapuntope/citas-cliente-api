package pe.edu.senati.citas_cliente_api.cita.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Horario;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Servicio;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Terapista;
import pe.edu.senati.citas_cliente_api.catalogo.repository.HorarioRepository;
import pe.edu.senati.citas_cliente_api.catalogo.repository.ServicioRepository;
import pe.edu.senati.citas_cliente_api.catalogo.repository.TerapistaRepository;
import pe.edu.senati.citas_cliente_api.catalogo.repository.TerapistaServicioRepository;
import pe.edu.senati.citas_cliente_api.cita.dto.CitaCrearRequest;
import pe.edu.senati.citas_cliente_api.cita.dto.CitaResponse;
import pe.edu.senati.citas_cliente_api.cita.entity.Cita;
import pe.edu.senati.citas_cliente_api.cita.repository.CitaRepository;
import pe.edu.senati.citas_cliente_api.cliente.entity.Cliente;
import pe.edu.senati.citas_cliente_api.cliente.repository.ClienteRepository;

/** Reglas de negocio para reservar y consultar citas de clientes. */
@Service
public class CitaService {

    private static final String ESTADO_RESERVADA = "RESERVADA";
    private static final String ESTADO_CANCELADA = "CANCELADA";

    private final CitaRepository citaRepository;
    private final ClienteRepository clienteRepository;
    private final TerapistaRepository terapistaRepository;
    private final ServicioRepository servicioRepository;
    private final TerapistaServicioRepository terapistaServicioRepository;
    private final HorarioRepository horarioRepository;

    public CitaService(
            CitaRepository citaRepository,
            ClienteRepository clienteRepository,
            TerapistaRepository terapistaRepository,
            ServicioRepository servicioRepository,
            TerapistaServicioRepository terapistaServicioRepository,
            HorarioRepository horarioRepository) {
        this.citaRepository = citaRepository;
        this.clienteRepository = clienteRepository;
        this.terapistaRepository = terapistaRepository;
        this.servicioRepository = servicioRepository;
        this.terapistaServicioRepository = terapistaServicioRepository;
        this.horarioRepository = horarioRepository;
    }

    /** 1. POST /api/citas - Registra una nueva cita validando reglas de negocio en orden. */
    @Transactional
    public CitaResponse crear(CitaCrearRequest request) {
        LocalDateTime inicioNueva = request.horaProgramada();
        if (inicioNueva == null || !inicioNueva.isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La hora programada debe estar en el futuro");
        }

        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "El cliente no existe"));

        Terapista terapista = terapistaRepository.findById(request.terapistaId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "La terapista no existe"));
        if (Boolean.FALSE.equals(terapista.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La terapista seleccionada no está activa");
        }

        Servicio servicio = servicioRepository.findById(request.servicioId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "El servicio no existe"));
        if (Boolean.FALSE.equals(servicio.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El servicio seleccionado no está activo");
        }

        if (!terapistaServicioRepository.existsByTerapistaIdAndServicioId(
                terapista.getId(), servicio.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La terapista no atiende ese servicio");
        }

        LocalDate fecha = inicioNueva.toLocalDate();
        LocalDateTime finNueva = inicioNueva.plusMinutes(servicio.getDuracion());
        int diaSemana = fecha.getDayOfWeek().getValue();
        List<Horario> horariosDia = horarioRepository
                .findByTerapistaIdAndDiaSemanaOrderByHoraInicioAsc(terapista.getId(), diaSemana);

        boolean cabeEnHorario = horariosDia.stream().anyMatch(h -> {
            LocalDateTime inicioHorario = fecha.atTime(h.getHoraInicio());
            LocalDateTime finHorario = fecha.atTime(h.getHoraFin());
            return !inicioNueva.isBefore(inicioHorario) && !finNueva.isAfter(finHorario);
        });
        if (!cabeEnHorario) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La cita no cabe dentro del horario de la terapista ese día");
        }

        List<Cita> citasDelDia = citaRepository.findByTerapistaIdAndHoraProgramadaBetweenAndEstadoNot(
                terapista.getId(),
                fecha.atStartOfDay(),
                fecha.atTime(LocalTime.MAX),
                ESTADO_CANCELADA);

        Map<Long, Integer> duracionesPorServicio = new HashMap<>();
        duracionesPorServicio.put(servicio.getId(), servicio.getDuracion());

        for (Cita existente : citasDelDia) {
            int duracionExistente = duracionesPorServicio.computeIfAbsent(
                    existente.getServicioId(),
                    servicioId -> servicioRepository.findById(servicioId)
                            .map(Servicio::getDuracion)
                            .orElse(servicio.getDuracion()));
            LocalDateTime inicioExistente = existente.getHoraProgramada();
            LocalDateTime finExistente = inicioExistente.plusMinutes(duracionExistente);

            if (inicioNueva.isBefore(finExistente) && inicioExistente.isBefore(finNueva)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La terapista ya tiene una cita programada en ese horario");
            }
        }

        Cita nueva = new Cita();
        nueva.setClienteId(cliente.getId());
        nueva.setTerapistaId(terapista.getId());
        nueva.setServicioId(servicio.getId());
        nueva.setRecepcionistaId(null);
        nueva.setHoraProgramada(inicioNueva);
        nueva.setHoraInicio(null);
        nueva.setHoraFin(null);
        nueva.setEstado(ESTADO_RESERVADA);
        nueva.setValoracion(null);

        Cita guardada = citaRepository.save(nueva);
        return aResponse(guardada, cliente, terapista, servicio);
    }

    /** 2. GET /api/citas/{id} - Obtiene el detalle de una cita por su ID. */
    public CitaResponse obtenerPorId(Long id) {
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada"));
        return aResponse(cita);
    }

    /** 3. GET /api/clientes/{id}/citas - Lista citas de un cliente (opcionalmente filtradas por estado). */
    public List<CitaResponse> listarPorCliente(Long clienteId, String estado) {
        List<Cita> citas = (estado != null && !estado.isBlank())
                ? citaRepository.findByClienteIdAndEstadoOrderByHoraProgramadaDesc(
                        clienteId, estado.trim().toUpperCase(Locale.ROOT))
                : citaRepository.findByClienteIdOrderByHoraProgramadaDesc(clienteId);
        return citas.stream().map(this::aResponse).toList();
    }

    /** 4. GET /api/clientes/{id}/citas/proximas - Lista citas RESERVADA desde ahora. */
    public List<CitaResponse> listarProximasPorCliente(Long clienteId) {
        return citaRepository
                .findByClienteIdAndEstadoAndHoraProgramadaGreaterThanEqualOrderByHoraProgramadaAsc(
                        clienteId, ESTADO_RESERVADA, LocalDateTime.now())
                .stream()
                .map(this::aResponse)
                .toList();
    }

    private CitaResponse aResponse(Cita cita) {
        Cliente cliente = clienteRepository.findById(cita.getClienteId()).orElse(null);
        Terapista terapista = terapistaRepository.findById(cita.getTerapistaId()).orElse(null);
        Servicio servicio = servicioRepository.findById(cita.getServicioId()).orElse(null);
        return aResponse(cita, cliente, terapista, servicio);
    }

    private CitaResponse aResponse(Cita c, Cliente cli, Terapista ter, Servicio serv) {
        String clienteNombre = (cli != null) ? cli.getNombres() + " " + cli.getApellidos() : null;
        String terapistaNombre = (ter != null) ? ter.getNombres() + " " + ter.getApellidos() : null;
        return new CitaResponse(
                c.getId(),
                c.getClienteId(),
                clienteNombre,
                c.getTerapistaId(),
                terapistaNombre,
                c.getServicioId(),
                serv != null ? serv.getTitulo() : null,
                serv != null ? serv.getCosto() : null,
                serv != null ? serv.getDuracion() : null,
                c.getHoraProgramada(),
                c.getHoraInicio(),
                c.getHoraFin(),
                c.getEstado(),
                c.getValoracion()
        );
    }
}
