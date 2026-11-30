package pe.edu.senati.citas_cliente_api.cita.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Horario;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Servicio;
import pe.edu.senati.citas_cliente_api.catalogo.repository.HorarioRepository;
import pe.edu.senati.citas_cliente_api.catalogo.repository.ServicioRepository;
import pe.edu.senati.citas_cliente_api.catalogo.repository.TerapistaServicioRepository;
import pe.edu.senati.citas_cliente_api.cita.dto.CancelarCitaRequest;
import pe.edu.senati.citas_cliente_api.cita.dto.CitaCambioResponse;
import pe.edu.senati.citas_cliente_api.cita.dto.ReprogramarCitaRequest;
import pe.edu.senati.citas_cliente_api.cita.dto.ValorarCitaRequest;
import pe.edu.senati.citas_cliente_api.cita.entity.Cita;
import pe.edu.senati.citas_cliente_api.cita.repository.CitaRepository;
import pe.edu.senati.citas_cliente_api.cliente.repository.ClienteRepository;

/** Reglas de negocio para cancelar, reprogramar y valorar citas del cliente. */
@Service
public class CitaCambioService {

    private static final String ESTADO_RESERVADA = "RESERVADA";
    private static final String ESTADO_CANCELADA = "CANCELADA";
    private static final String ESTADO_ATENDIDA = "ATENDIDA";

    private final CitaRepository citaRepository;
    private final ClienteRepository clienteRepository;
    private final ServicioRepository servicioRepository;
    private final TerapistaServicioRepository terapistaServicioRepository;
    private final HorarioRepository horarioRepository;

    public CitaCambioService(
            CitaRepository citaRepository,
            ClienteRepository clienteRepository,
            ServicioRepository servicioRepository,
            TerapistaServicioRepository terapistaServicioRepository,
            HorarioRepository horarioRepository) {
        this.citaRepository = citaRepository;
        this.clienteRepository = clienteRepository;
        this.servicioRepository = servicioRepository;
        this.terapistaServicioRepository = terapistaServicioRepository;
        this.horarioRepository = horarioRepository;
    }

    /** Cancela una cita en estado RESERVADA perteneciente al cliente indicado. */
    @Transactional
    public CitaCambioResponse cancelar(Long id, CancelarCitaRequest request) {
        Cita cita = buscarCitaDelCliente(id, request.clienteId());
        if (!ESTADO_RESERVADA.equals(cita.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Solo se pueden cancelar citas en estado RESERVADA");
        }
        cita.setEstado(ESTADO_CANCELADA);
        return aResponse(citaRepository.save(cita));
    }

    /** Reprograma una cita en estado RESERVADA validando las reglas de reserva sin contar la propia cita. */
    @Transactional
    public CitaCambioResponse reprogramar(Long id, ReprogramarCitaRequest request) {
        Cita cita = buscarCitaDelCliente(id, request.clienteId());
        if (!ESTADO_RESERVADA.equals(cita.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Solo se pueden reprogramar citas en estado RESERVADA");
        }

        validarNuevaHora(cita, request.clienteId(), request.horaProgramada());
        cita.setHoraProgramada(request.horaProgramada());
        return aResponse(citaRepository.save(cita));
    }

    /** Registra la valoración (1 a 5) de una cita ATENDIDA que aún no ha sido valorada. */
    @Transactional
    public CitaCambioResponse valorar(Long id, ValorarCitaRequest request) {
        Cita cita = buscarCitaDelCliente(id, request.clienteId());
        if (!ESTADO_ATENDIDA.equals(cita.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Solo se pueden valorar citas en estado ATENDIDA");
        }
        if (cita.getValoracion() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cita ya tiene una valoración");
        }

        cita.setValoracion(request.valoracion());
        return aResponse(citaRepository.save(cita));
    }

    private Cita buscarCitaDelCliente(Long citaId, Long clienteId) {
        Cita cita = citaRepository.findById(citaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada"));
        if (!cita.getClienteId().equals(clienteId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "No puedes modificar una cita de otro cliente");
        }
        return cita;
    }

    private void validarNuevaHora(Cita cita, Long clienteId, LocalDateTime horaProgramada) {
        if (!horaProgramada.isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La hora programada debe estar en el futuro");
        }
        if (!clienteRepository.existsById(clienteId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El cliente no existe");
        }
        if (!terapistaServicioRepository.existsByTerapistaIdAndServicioId(
                cita.getTerapistaId(), cita.getServicioId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La terapista no atiende ese servicio");
        }

        int duracion = servicioRepository.findById(cita.getServicioId())
                .map(Servicio::getDuracion)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El servicio no existe"));

        LocalDate fecha = horaProgramada.toLocalDate();
        LocalDateTime finNuevaCita = horaProgramada.plusMinutes(duracion);
        int diaSemana = fecha.getDayOfWeek().getValue();
        List<Horario> horarios = horarioRepository
                .findByTerapistaIdAndDiaSemanaOrderByHoraInicioAsc(cita.getTerapistaId(), diaSemana);

        boolean cabeEnHorario = horarios.stream().anyMatch(h -> {
            LocalDateTime inicioHorario = fecha.atTime(h.getHoraInicio());
            LocalDateTime finHorario = fecha.atTime(h.getHoraFin());
            return !horaProgramada.isBefore(inicioHorario) && !finNuevaCita.isAfter(finHorario);
        });
        if (!cabeEnHorario) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La cita no cabe dentro del horario de la terapista ese día");
        }

        List<Cita> citasDelDia = citaRepository.findByTerapistaIdAndHoraProgramadaBetweenAndEstadoNot(
                cita.getTerapistaId(),
                fecha.atStartOfDay(),
                fecha.atTime(LocalTime.MAX),
                ESTADO_CANCELADA);

        if (seCruzaConOtraCita(cita.getId(), horaProgramada, finNuevaCita, citasDelDia, duracion)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "La terapista ya tiene una cita en ese horario");
        }
    }

    private boolean seCruzaConOtraCita(
            Long citaIdActual,
            LocalDateTime nuevaInicio,
            LocalDateTime nuevaFin,
            List<Cita> citasDelDia,
            int duracionPorDefecto) {
        Map<Long, Integer> duracionesPorServicio = new HashMap<>();
        for (Cita otraCita : citasDelDia) {
            if (otraCita.getId().equals(citaIdActual)) {
                continue;
            }
            int otraDuracion = duracionesPorServicio.computeIfAbsent(
                    otraCita.getServicioId(),
                    servicioId -> servicioRepository.findById(servicioId)
                            .map(Servicio::getDuracion)
                            .orElse(duracionPorDefecto));
            LocalDateTime otraInicio = otraCita.getHoraProgramada();
            LocalDateTime otraFin = otraInicio.plusMinutes(otraDuracion);
            if (nuevaInicio.isBefore(otraFin) && otraInicio.isBefore(nuevaFin)) {
                return true;
            }
        }
        return false;
    }

    private CitaCambioResponse aResponse(Cita c) {
        return new CitaCambioResponse(
                c.getId(),
                c.getClienteId(),
                c.getTerapistaId(),
                c.getServicioId(),
                c.getRecepcionistaId(),
                c.getHoraProgramada(),
                c.getHoraInicio(),
                c.getHoraFin(),
                c.getEstado(),
                c.getValoracion());
    }
}
