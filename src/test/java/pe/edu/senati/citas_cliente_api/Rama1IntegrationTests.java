package pe.edu.senati.citas_cliente_api;

import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.senati.citas_cliente_api.seguridad.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Transactional
class Rama1IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Test
    void loginAnaDevuelve200YSesionSinPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ana.quispe@correo.com",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuarioId").value(13))
                .andExpect(jsonPath("$.email").value("ana.quispe@correo.com"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.clienteId").value(1))
                .andExpect(jsonPath("$.nombre").value("Ana María Quispe Huamán"))
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.expiraEnMinutos").value(60))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void loginCredencialesIncorrectasDevuelve401ConMismoMensaje() throws Exception {
        MvcResult correoInexistente = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "no.existe@correo.com",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andReturn();

        MvcResult claveIncorrecta = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ana.quispe@correo.com",
                                  "password": "OtraClave"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andReturn();

        assertEquals("Correo o contraseña incorrectos", correoInexistente.getResponse().getErrorMessage());
        assertEquals("Correo o contraseña incorrectos", claveIncorrecta.getResponse().getErrorMessage());
    }

    @Test
    void loginNuevoClienteSinPerfilDevuelve403() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "nuevo.cliente@correo.com",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andReturn();

        assertEquals("La cuenta aún no tiene datos de cliente", result.getResponse().getErrorMessage());
    }

    @Test
    void loginClienteInactivoDevuelve403() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ricardo.vilchez@correo.com",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andReturn();

        assertEquals("El usuario está inactivo", result.getResponse().getErrorMessage());
    }

    @Test
    void loginRolNoPermitidoDevuelve403() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "gerente@terapias.pe",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andReturn();

        assertEquals("Esta API es solo para clientes (rol: CLIENTE)", result.getResponse().getErrorMessage());
    }

    @Test
    void loginDatosInvalidosDevuelve400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "correo-invalido",
                                  "password": ""
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registroNuevoYMismoCorreoDevuelve201YLuego409() throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombres": "María Elena",
                                  "apellidos": "López Paredes",
                                  "dni": "74561238",
                                  "fechaNacimiento": "1996-05-14",
                                  "telefono": "987111222",
                                  "email": "maria.lopez@correo.com",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuarioId", notNullValue()))
                .andExpect(jsonPath("$.email").value("maria.lopez@correo.com"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.clienteId", notNullValue()))
                .andExpect(jsonPath("$.nombre").value("María Elena López Paredes"))
                .andExpect(jsonPath("$.password").doesNotExist());

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombres": "Otra",
                                  "apellidos": "Persona",
                                  "dni": "79998887",
                                  "fechaNacimiento": "1994-01-10",
                                  "telefono": "987333444",
                                  "email": "maria.lopez@correo.com",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void registroDniDeAnaDevuelve409() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombres": "Ana María",
                                  "apellidos": "Quispe Huamán",
                                  "dni": "70123451",
                                  "fechaNacimiento": "1990-03-15",
                                  "telefono": "951000001",
                                  "email": "ana.otra@correo.com",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isConflict())
                .andReturn();

        assertEquals("El DNI ya tiene una cuenta, inicie sesión", result.getResponse().getErrorMessage());
    }

    @Test
    void registroTeresaConFechaIncorrectaDevuelve409() throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombres": "Teresa",
                                  "apellidos": "Ponce Aguilar",
                                  "dni": "71123451",
                                  "fechaNacimiento": "1960-01-01",
                                  "telefono": "987654321",
                                  "email": "teresa.ponce@correo.com",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void registroTeresaConSuFechaVinculaCuenta201() throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombres": "Teresa",
                                  "apellidos": "Ponce Aguilar",
                                  "dni": "71123451",
                                  "fechaNacimiento": "1958-08-03",
                                  "telefono": "987654321",
                                  "email": "teresa.ponce@correo.com",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("teresa.ponce@correo.com"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.clienteId").value(11))
                .andExpect(jsonPath("$.nombre").value("Teresa Ponce Aguilar"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "teresa.ponce@correo.com",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clienteId").value(11));
    }

    @Test
    void verPerfilCliente1YInexistente() throws Exception {
        String authAna = bearerTokenAna();

        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", authAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombres").value("Ana María"))
                .andExpect(jsonPath("$.dni").value("70123451"));

        mockMvc.perform(get("/api/clientes/999")
                        .header("Authorization", authAna))
                .andExpect(status().isForbidden());

        String tokenInexistente = "Bearer " + jwtService.generar(
                "fantasma@correo.com",
                Map.of("usuarioId", 999L, "rol", "CLIENTE", "clienteId", 999L));
        mockMvc.perform(get("/api/clientes/999")
                        .header("Authorization", tokenInexistente))
                .andExpect(status().isNotFound());
    }

    @Test
    void editarTelefonoCliente1Devuelve200() throws Exception {
        mockMvc.perform(put("/api/clientes/1")
                        .header("Authorization", bearerTokenAna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombres": "Ana María",
                                  "apellidos": "Quispe Huamán",
                                  "telefono": "951000999",
                                  "correo": "ana.quispe@correo.com"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.telefono").value("951000999"))
                .andExpect(jsonPath("$.dni").value("70123451"))
                .andExpect(jsonPath("$.fechaNacimiento").value("1990-03-15"));
    }

    @Test
    void listarNombresDevuelveTerapistasYServicios() throws Exception {
        mockMvc.perform(get("/api/nombres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.terapistas.1").value("María Gutiérrez León"))
                .andExpect(jsonPath("$.servicios.1").value("Fisioterapia"));
    }

    @Test
    void seguridadPaso3JwtEnLoginYRutas() throws Exception {
        String tokenAna = obtenerTokenAna();

        // Con token válido -> 200
        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", "Bearer " + tokenAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        // Sin token (No Auth) -> 401 con mensaje JSON
        mockMvc.perform(get("/api/clientes/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Falta el token o no es válido. Inicia sesión otra vez"));

        // Con token alterado -> 401
        String tokenAlterado = tokenAna.substring(0, tokenAna.length() - 1)
                + (tokenAna.endsWith("A") ? "B" : "A");
        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", "Bearer " + tokenAlterado))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Con Basic Auth (ya no se usa) -> 401
        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", basicAuth("ana.quispe@correo.com", "Clave123")))
                .andExpect(status().isUnauthorized());

        // Con token de otro rol (GERENTE) -> 403 con mensaje JSON
        String tokenGerente = jwtService.generar(
                "gerente@terapias.pe",
                Map.of("usuarioId", 1L, "rol", "GERENTE"));
        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Tu rol no puede usar este recurso"));

        // Token de Ana (cliente 1) en GET /api/clientes/2 -> 403 (OWASP API1)
        mockMvc.perform(get("/api/clientes/2")
                        .header("Authorization", "Bearer " + tokenAna))
                .andExpect(status().isForbidden());

        // Error de negocio con token válido (cita id inexistente) -> 404 (no 401)
        mockMvc.perform(get("/api/citas/999")
                        .header("Authorization", "Bearer " + tokenAna))
                .andExpect(status().isNotFound());
    }

    private String obtenerTokenAna() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ana.quispe@correo.com",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private String bearerTokenAna() throws Exception {
        return "Bearer " + obtenerTokenAna();
    }

    private String basicAuth(String email, String password) {
        String credenciales = email + ":" + password;
        return "Basic " + Base64.getEncoder().encodeToString(credenciales.getBytes(StandardCharsets.UTF_8));
    }
}
