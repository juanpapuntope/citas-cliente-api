package pe.edu.senati.citas_cliente_api.catalogo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/** Relación entre terapistas y los servicios que atienden (solo lectura). */
@Entity
@Table(name = "terapista_servicios")
@Immutable
public class TerapistaServicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "terapista_id", nullable = false)
    private Long terapistaId;

    @Column(name = "servicio_id", nullable = false)
    private Long servicioId;

    public TerapistaServicio() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTerapistaId() {
        return terapistaId;
    }

    public void setTerapistaId(Long terapistaId) {
        this.terapistaId = terapistaId;
    }

    public Long getServicioId() {
        return servicioId;
    }

    public void setServicioId(Long servicioId) {
        this.servicioId = servicioId;
    }
}
