package pe.edu.senati.citas_cliente_api.nombres.dto;

import java.util.Map;

/** Diccionario de nombres por ID para terapistas y servicios. */
public record NombresResponse(
        Map<Long, String> terapistas,
        Map<Long, String> servicios) {
}
