package pe.edu.senati.citas_cliente_api;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.senati.citas_cliente_api.seguridad.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Transactional
class SeguridadPaso5IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Test
    void corsPermiteOrigenesConfiguradosYRechazaOrigenNoPermitido() throws Exception {
        mockMvc.perform(options("/api/clientes/1")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        mockMvc.perform(options("/api/citas/27/cancelar")
                        .header("Origin", "http://localhost:8081")
                        .header("Access-Control-Request-Method", "PATCH"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8081"));

        mockMvc.perform(options("/api/clientes/1")
                        .header("Origin", "http://sitio-malo.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("Invalid CORS request")));
    }

    @Test
    void tokenFirmadoConOtraClaveSecretaOTokenInvalidoDevuelve401EnJson() throws Exception {
        JwtService otroJwt = new JwtService("otra-clave-secreta-distinta-de-32-caracteres", 60);
        String tokenConOtraClave = otroJwt.generar(
                "ana.quispe@correo.com",
                Map.of("usuarioId", 13L, "rol", "CLIENTE", "clienteId", 1L));

        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", "Bearer " + tokenConOtraClave))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Falta el token o no es válido. Inicia sesión otra vez"));

        String tokenValido = jwtService.generar(
                "ana.quispe@correo.com",
                Map.of("usuarioId", 13L, "rol", "CLIENTE", "clienteId", 1L));
        String tokenAlterado = tokenValido.substring(0, tokenValido.length() - 1)
                + (tokenValido.endsWith("a") ? "b" : "a");

        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", "Bearer " + tokenAlterado))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        JwtService jwtExpirado = new JwtService("citas-cliente-api-clave-solo-para-desarrollo-cambiar", -1);
        String tokenVencido = jwtExpirado.generar(
                "ana.quispe@correo.com",
                Map.of("usuarioId", 13L, "rol", "CLIENTE", "clienteId", 1L));

        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", "Bearer " + tokenVencido))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void sinTokenOBasicAuthDevuelve401YRolDistintoDeClienteDevuelve403() throws Exception {
        mockMvc.perform(get("/api/clientes/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        String basicAuth = Base64.getEncoder()
                .encodeToString("ana.quispe@correo.com:Clave123".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", "Basic " + basicAuth))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        String tokenGerente = jwtService.generar(
                "gerente@terapias.pe",
                Map.of("usuarioId", 1L, "rol", "GERENTE"));
        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Tu rol no puede usar este recurso"));
    }

    @Test
    void rutasPublicasYErrorDeNegocioConTokenRespondenCorrectamente() throws Exception {
        mockMvc.perform(get("/api/catalogo/servicios"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/nombres"))
                .andExpect(status().isOk());

        String tokenAna = jwtService.generar(
                "ana.quispe@correo.com",
                Map.of("usuarioId", 13L, "rol", "CLIENTE", "clienteId", 1L));
        mockMvc.perform(get("/api/citas/999")
                        .header("Authorization", "Bearer " + tokenAna))
                .andExpect(status().isNotFound());
    }
}
