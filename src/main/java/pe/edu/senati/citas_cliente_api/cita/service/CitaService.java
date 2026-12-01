package pe.edu.senati.citas_cliente_api.cita.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Horario;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Servicio;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Terapista;
import pe.edu.senati.citas_cliente_api.catalogo.repository.TerapistaRepository;
import pe.edu.senati.citas_cliente_api.cita.dto.CitaCrearRequest;
import pe.edu.senati.citas_cliente_api.cita.dto.CitaResponse;
import pe.edu.senati.citas_cliente_api.cita.entity.Cita;
import pe.edu.senati.citas_cliente_api.cita.repository.CitaRepository;
import pe.edu.senati.citas_cliente_api.cliente.entity.Cliente;
import pe.edu.senati.citas_cliente_api.cliente.repository.ClienteRepository;
import pe.edu.senati.citas_cliente_api.seguridad.SesionActual;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** Reglas de negocio para reservar y consultar citas médicas/terapéuticas. */
@Service
public class CitaService {

    private final CitaRepository citaRepository;
    private final ClienteRepository clienteRepository;
    private final TerapistaRepository terapistaRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public CitaService(
            CitaRepository citaRepository,
            ClienteRepository clienteRepository,
            TerapistaRepository terapistaRepository) {
        this.citaRepository = citaRepository;
        this.clienteRepository = clienteRepository;
        this.terapistaRepository = terapistaRepository;
    }

    /** 1. POST /api/citas - Registra una nueva cita validando catálogo, horario y disponibilidad. */
    @Transactional
    public CitaResponse crear(CitaCrearRequest request) {
        Long clienteId = SesionActual.id("clienteId");
        Cliente cliente = buscarCliente(clienteId);
        Terapista terapista = buscarTerapista(request.terapistaId());
        Servicio servicio = buscarServicio(request.servicioId());

        if (Boolean.FALSE.equals(terapista.getActivo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El terapista seleccionado no está activo");
        }
        if (Boolean.FALSE.equals(servicio.getActivo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El servicio seleccionado no está activo");
        }

        // Validar que el terapista atienda ese servicio
        if (!citaRepository.existeTerapistaServicio(terapista.getId(), servicio.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El terapista seleccionado no brinda el servicio indicado");
        }

        LocalDateTime inicioNueva = request.horaProgramada();
        LocalDateTime finNueva = inicioNueva.plusMinutes(servicio.getDuracion());

        // Validar horario laboral del terapista para ese día de la semana (1=Lunes ... 6=Sábado)
        int diaSemana = inicioNueva.getDayOfWeek().getValue();
        List<Horario> horariosDia = citaRepository.buscarHorariosTerapistaDia(terapista.getId(), diaSemana);

        if (horariosDia.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El terapista no atiende en el día seleccionado");
        }

        LocalTime horaInicioCita = inicioNueva.toLocalTime();
        LocalTime horaFinCita = finNueva.toLocalTime();
        boolean dentroDeHorario = horariosDia.stream().anyMatch(h ->
                !horaInicioCita.isBefore(h.getHoraInicio())
                && !horaFinCita.isAfter(h.getHoraFin())
                && inicioNueva.toLocalDate().equals(finNueva.toLocalDate()));

        if (!dentroDeHorario) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La hora programada está fuera del horario de atención del terapista");
        }

        // Validar que no exista cruce con otra cita activa del mismo terapista
        LocalDateTime inicioDia = inicioNueva.toLocalDate().atStartOfDay();
        LocalDateTime finDia = inicioDia.plusDays(1);
        List<Cita> citasDelDia = citaRepository.buscarCitasActivasTerapistaEnDia(
                terapista.getId(), inicioDia, finDia);

        for (Cita existente : citasDelDia) {
            Servicio servExistente = entityManager.find(Servicio.class, existente.getServicioId());
            int duracionExistente = (servExistente != null && servExistente.getDuracion() != null)
                    ? servExistente.getDuracion()
                    : 60;
            LocalDateTime inicioExistente = existente.getHoraProgramada();
            LocalDateTime finExistente = inicioExistente.plusMinutes(duracionExistente);

            boolean hayCruce = inicioNueva.isBefore(finExistente) && finNueva.isAfter(inicioExistente);
            if (hayCruce) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "El terapista ya tiene una cita programada en ese rango horario");
            }
        }

        Cita nueva = new Cita();
        nueva.setClienteId(cliente.getId());
        nueva.setTerapistaId(terapista.getId());
        nueva.setServicioId(servicio.getId());
        nueva.setHoraProgramada(inicioNueva);
        nueva.setEstado("RESERVADA");

        Cita guardada = citaRepository.save(nueva);
        return aResponse(guardada, cliente, terapista, servicio);
    }

    /** 2. GET /api/citas/{id} - Obtiene el detalle de una cita por su ID. */
    public CitaResponse obtenerPorId(Long id) {
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada"));
        if (!cita.getClienteId().equals(SesionActual.id("clienteId"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Esta cita no es tuya");
        }
        return aResponse(cita);
    }

    /** 3. GET /api/clientes/{id}/citas - Lista todo el historial de citas de un cliente. */
    public List<CitaResponse> listarPorCliente(Long clienteId) {
        SesionActual.exigirPropio("clienteId", clienteId);
        buscarCliente(clienteId);
        return citaRepository.findByClienteIdOrderByHoraProgramadaDesc(clienteId)
                .stream()
                .map(this::aResponse)
                .toList();
    }

    /** 4. GET /api/clientes/{id}/citas/proximas - Lista las citas futuras activas de un cliente. */
    public List<CitaResponse> listarProximasPorCliente(Long clienteId) {
        SesionActual.exigirPropio("clienteId", clienteId);
        buscarCliente(clienteId);
        return citaRepository
                .findByClienteIdAndHoraProgramadaAfterAndEstadoNotOrderByHoraProgramadaAsc(
                        clienteId, LocalDateTime.now(), "CANCELADA")
                .stream()
                .map(this::aResponse)
                .toList();
    }

    private Cliente buscarCliente(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
    }

    private Terapista buscarTerapista(Long id) {
        return terapistaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Terapista no encontrado"));
    }

    private Servicio buscarServicio(Long id) {
        Servicio servicio = entityManager.find(Servicio.class, id);
        if (servicio == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Servicio no encontrado");
        }
        return servicio;
    }

    private CitaResponse aResponse(Cita cita) {
        Cliente cliente = clienteRepository.findById(cita.getClienteId()).orElse(null);
        Terapista terapista = terapistaRepository.findById(cita.getTerapistaId()).orElse(null);
        Servicio servicio = entityManager.find(Servicio.class, cita.getServicioId());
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