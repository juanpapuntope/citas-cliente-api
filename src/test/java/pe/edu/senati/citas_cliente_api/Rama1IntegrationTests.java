package pe.edu.senati.citas_cliente_api;

import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Transactional
class Rama1IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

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
        String authAna = basicAuth("ana.quispe@correo.com", "Clave123");

        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", authAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombres").value("Ana María"))
                .andExpect(jsonPath("$.dni").value("70123451"));

        mockMvc.perform(get("/api/clientes/999")
                        .header("Authorization", authAna))
                .andExpect(status().isNotFound());
    }

    @Test
    void editarTelefonoCliente1Devuelve200() throws Exception {
        mockMvc.perform(put("/api/clientes/1")
                        .header("Authorization", basicAuth("ana.quispe@correo.com", "Clave123"))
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
    void seguridadPaso2BasicAuthYRoles() throws Exception {
        // Sin autenticación -> 401
        mockMvc.perform(get("/api/clientes/1"))
                .andExpect(status().isUnauthorized());

        // Basic Auth con Ana -> 200
        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", basicAuth("ana.quispe@correo.com", "Clave123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        // Basic Auth con contraseña equivocada -> 401
        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", basicAuth("ana.quispe@correo.com", "Incorrecta")))
                .andExpect(status().isUnauthorized());

        // Login sigue siendo público -> 200
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ana.quispe@correo.com",
                                  "password": "Clave123"
                                }
                                """))
                .andExpect(status().isOk());

        // Basic Auth con otro rol (GERENTE) -> 403
        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", basicAuth("gerente@terapias.pe", "Clave123")))
                .andExpect(status().isForbidden());
    }

    private String basicAuth(String email, String password) {
        String credenciales = email + ":" + password;
        return "Basic " + Base64.getEncoder().encodeToString(credenciales.getBytes(StandardCharsets.UTF_8));
    }
}
