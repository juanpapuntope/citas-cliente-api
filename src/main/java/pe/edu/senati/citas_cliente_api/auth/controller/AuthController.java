package pe.edu.senati.citas_cliente_api.auth.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.senati.citas_cliente_api.auth.dto.LoginRequest;
import pe.edu.senati.citas_cliente_api.auth.dto.RegistroRequest;
import pe.edu.senati.citas_cliente_api.auth.dto.SesionResponse;
import pe.edu.senati.citas_cliente_api.auth.service.AuthService;

/** Rutas HTTP para login y registro de clientes. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public SesionResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public SesionResponse registrar(@Valid @RequestBody RegistroRequest request) {
        return authService.registrar(request);
    }
}
