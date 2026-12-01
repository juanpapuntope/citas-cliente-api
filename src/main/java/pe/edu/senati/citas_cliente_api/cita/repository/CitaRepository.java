package pe.edu.senati.citas_cliente_api.cita.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.senati.citas_cliente_api.catalogo.entity.Horario;
import pe.edu.senati.citas_cliente_api.cita.entity.Cita;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    List<Cita> findByTerapistaIdAndHoraProgramadaBetweenAndEstadoNot(
            Long terapistaId,
            LocalDateTime inicio,
            LocalDateTime fin,
            String estadoExcluido);

    /** Historial completo de citas de un cliente, ordenadas de la más reciente a la más antigua. */
    List<Cita> findByClienteIdOrderByHoraProgramadaDesc(Long clienteId);

    /** Próximas citas activas de un cliente (a partir de la fecha/hora actual y sin cancelar). */
    List<Cita> findByClienteIdAndHoraProgramadaAfterAndEstadoNotOrderByHoraProgramadaAsc(
            Long clienteId, LocalDateTime ahora, String estadoExcluido);

    /** Verifica si el terapista brinda el servicio solicitado. */
    @Query("SELECT COUNT(ts) > 0 FROM TerapistaServicio ts WHERE ts.terapistaId = :terapistaId AND ts.servicioId = :servicioId")
    boolean existeTerapistaServicio(@Param("terapistaId") Long terapistaId, @Param("servicioId") Long servicioId);

    /** Obtiene los horarios de atención de un terapista en un día de la semana (1=Lunes ... 6=Sábado). */
    @Query("SELECT h FROM Horario h WHERE h.terapistaId = :terapistaId AND h.diaSemana = :diaSemana")
    List<Horario> buscarHorariosTerapistaDia(@Param("terapistaId") Long terapistaId, @Param("diaSemana") Integer diaSemana);

    /** Lista las citas activas (no canceladas) de un terapista dentro de un día completo para validar cruces. */
    @Query("SELECT c FROM Cita c WHERE c.terapistaId = :terapistaId AND c.estado <> 'CANCELADA' AND c.horaProgramada >= :inicioDia AND c.horaProgramada < :finDia")
    List<Cita> buscarCitasActivasTerapistaEnDia(
            @Param("terapistaId") Long terapistaId,
            @Param("inicioDia") LocalDateTime inicioDia,
            @Param("finDia") LocalDateTime finDia);

    /** Historial de citas de un cliente filtrado por estado, las más recientes primero. */
    List<Cita> findByClienteIdAndEstadoOrderByHoraProgramadaDesc(Long clienteId, String estado);

    /** Próximas citas en estado RESERVADA de un cliente a partir de ahora, ordenadas cronológicamente. */
    List<Cita> findByClienteIdAndEstadoAndHoraProgramadaGreaterThanEqualOrderByHoraProgramadaAsc(
            Long clienteId, String estado, LocalDateTime ahora);
}
