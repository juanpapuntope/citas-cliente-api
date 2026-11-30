package pe.edu.senati.citas_cliente_api.catalogo.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.senati.citas_cliente_api.catalogo.dto.DisponibilidadResponse;
import pe.edu.senati.citas_cliente_api.catalogo.dto.ServicioResponse;
import pe.edu.senati.citas_cliente_api.catalogo.dto.TerapistaCatalogoResponse;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Horario;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Servicio;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Terapista;
import pe.edu.senati.citas_cliente_api.catalogo.entity.TerapistaServicio;
import pe.edu.senati.citas_cliente_api.catalogo.repository.HorarioRepository;
import pe.edu.senati.citas_cliente_api.catalogo.repository.ServicioRepository;
import pe.edu.senati.citas_cliente_api.catalogo.repository.TerapistaRepository;
import pe.edu.senati.citas_cliente_api.catalogo.repository.TerapistaServicioRepository;
import pe.edu.senati.citas_cliente_api.cita.entity.Cita;
import pe.edu.senati.citas_cliente_api.cita.repository.CitaRepository;

/** Reglas de negocio para consultar el catálogo de servicios, terapistas y disponibilidad de horas. */
@Service
public class CatalogoService {

    private static final String ESTADO_CANCELADA = "CANCELADA";
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ServicioRepository servicioRepository;
    private final TerapistaRepository terapistaRepository;
    private final TerapistaServicioRepository terapistaServicioRepository;
    private final HorarioRepository horarioRepository;
    private final CitaRepository citaRepository;

    public CatalogoService(
            ServicioRepository servicioRepository,
            TerapistaRepository terapistaRepository,
            TerapistaServicioRepository terapistaServicioRepository,
            HorarioRepository horarioRepository,
            CitaRepository citaRepository) {
        this.servicioRepository = servicioRepository;
        this.terapistaRepository = terapistaRepository;
        this.terapistaServicioRepository = terapistaServicioRepository;
        this.horarioRepository = horarioRepository;
        this.citaRepository = citaRepository;
    }

    /** Lista los servicios activos ordenados alfabéticamente por título. */
    public List<ServicioResponse> listarServiciosActivos() {
        return servicioRepository.findByActivoTrueOrderByTituloAsc().stream()
                .map(this::aServicioResponse)
                .toList();
    }

    /** Lista las terapistas activas que atienden un servicio específico. */
    public List<TerapistaCatalogoResponse> listarTerapistasPorServicio(Long servicioId) {
        if (!servicioRepository.existsById(servicioId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Servicio no encontrado");
        }

        List<Long> terapistaIds = terapistaServicioRepository.findByServicioId(servicioId).stream()
                .map(TerapistaServicio::getTerapistaId)
                .toList();

        return terapistaRepository.findAllById(terapistaIds).stream()
                .filter(t -> Boolean.TRUE.equals(t.getActivo()))
                .sorted(Comparator.comparing(Terapista::getId))
                .map(t -> new TerapistaCatalogoResponse(t.getId(), t.getNombres() + " " + t.getApellidos()))
                .toList();
    }

    /** Calcula las horas libres de una terapista para un servicio en la fecha indicada (o hoy si no se envía). */
    public DisponibilidadResponse consultarDisponibilidad(Long terapistaId, Long servicioId, LocalDate fecha) {
        if (terapistaId == null || servicioId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Los parámetros terapistaId y servicioId son obligatorios");
        }

        Terapista terapista = terapistaRepository.findById(terapistaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Terapista no encontrada"));
        if (!Boolean.TRUE.equals(terapista.getActivo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La terapista no está activa");
        }

        Servicio servicio = servicioRepository.findById(servicioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Servicio no encontrado"));
        if (!Boolean.TRUE.equals(servicio.getActivo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El servicio no está activo");
        }

        if (!terapistaServicioRepository.existsByTerapistaIdAndServicioId(terapistaId, servicioId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La terapista no atiende ese servicio");
        }

        LocalDate fechaConsulta = (fecha != null) ? fecha : LocalDate.now();
        int duracion = servicio.getDuracion();

        LocalDate hoy = LocalDate.now();
        if (fechaConsulta.isBefore(hoy)) {
            return new DisponibilidadResponse(terapistaId, servicioId, fechaConsulta, duracion, List.of());
        }

        int diaSemana = fechaConsulta.getDayOfWeek().getValue();
        List<Horario> horarios = horarioRepository
                .findByTerapistaIdAndDiaSemanaOrderByHoraInicioAsc(terapistaId, diaSemana);

        if (horarios.isEmpty()) {
            return new DisponibilidadResponse(terapistaId, servicioId, fechaConsulta, duracion, List.of());
        }

        List<Cita> citasDelDia = citaRepository.findByTerapistaIdAndHoraProgramadaBetweenAndEstadoNot(
                terapistaId,
                fechaConsulta.atStartOfDay(),
                fechaConsulta.atTime(LocalTime.MAX),
                ESTADO_CANCELADA);

        Map<Long, Integer> duracionesPorServicio = new HashMap<>();
        duracionesPorServicio.put(servicioId, duracion);
        for (Cita cita : citasDelDia) {
            duracionesPorServicio.computeIfAbsent(
                    cita.getServicioId(),
                    id -> servicioRepository.findById(id).map(Servicio::getDuracion).orElse(duracion));
        }

        LocalTime ahora = LocalTime.now();
        boolean esHoy = fechaConsulta.equals(hoy);
        List<String> horasLibres = new ArrayList<>();

        for (Horario horario : horarios) {
            LocalTime bloqueInicio = horario.getHoraInicio();
            LocalTime horarioFin = horario.getHoraFin();

            while (!bloqueInicio.plusMinutes(duracion).isAfter(horarioFin)) {
                LocalTime bloqueFin = bloqueInicio.plusMinutes(duracion);

                boolean yaPaso = esHoy && !bloqueInicio.isAfter(ahora);
                if (!yaPaso && !seCruzaConCita(bloqueInicio, bloqueFin, citasDelDia, duracionesPorServicio, duracion)) {
                    horasLibres.add(bloqueInicio.format(FORMATO_HORA));
                }

                bloqueInicio = bloqueFin;
            }
        }

        return new DisponibilidadResponse(terapistaId, servicioId, fechaConsulta, duracion, horasLibres);
    }

    private boolean seCruzaConCita(
            LocalTime bloqueInicio,
            LocalTime bloqueFin,
            List<Cita> citasDelDia,
            Map<Long, Integer> duracionesPorServicio,
            int duracionPorDefecto) {
        for (Cita cita : citasDelDia) {
            LocalTime citaInicio = cita.getHoraProgramada().toLocalTime();
            int duracionCita = duracionesPorServicio.getOrDefault(cita.getServicioId(), duracionPorDefecto);
            LocalTime citaFin = citaInicio.plusMinutes(duracionCita);

            if (bloqueInicio.isBefore(citaFin) && citaInicio.isBefore(bloqueFin)) {
                return true;
            }
        }
        return false;
    }

    private ServicioResponse aServicioResponse(Servicio s) {
        return new ServicioResponse(
                s.getId(),
                s.getTitulo(),
                s.getDescripcion(),
                s.getCosto(),
                s.getDuracion(),
                s.getFoto(),
                s.getActivo());
    }
}
