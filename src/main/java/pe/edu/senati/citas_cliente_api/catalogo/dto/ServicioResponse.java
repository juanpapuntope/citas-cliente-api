package pe.edu.senati.citas_cliente_api.catalogo.dto;

import java.math.BigDecimal;

/** Datos de un servicio activo del catálogo. */
public record ServicioResponse(
        Long id,
        String titulo,
        String descripcion,
        BigDecimal costo,
        Integer duracion,
        String foto,
        Boolean activo) {
}
