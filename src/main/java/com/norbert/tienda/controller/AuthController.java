package com.norbert.tienda.controller;

import com.norbert.tienda.config.OpenApiConfig;
import com.norbert.tienda.dto.auth.AuthResponse;
import com.norbert.tienda.dto.auth.LoginRequest;
import com.norbert.tienda.dto.auth.RegisterRequest;
import com.norbert.tienda.dto.auth.UsuarioAuthDto;
import com.norbert.tienda.exception.ErrorResponse;
import com.norbert.tienda.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticacion", description = "Registro de clientes, inicio de sesion, perfil autenticado y renovacion de token JWT")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(
            summary = "Registrar nuevo cliente",
            description = "Crea una nueva cuenta siempre con rol CLIENTE y retorna un token JWT listo para usar"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cliente registrado; retorna token JWT",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "400", description = "Datos de registro invalidos (validacion de campos)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "El correo o el RUN ya estan registrados",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.registrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    @Operation(
            summary = "Iniciar sesion",
            description = "Autentica al usuario por correo y contrasena y retorna un token JWT Bearer"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login exitoso; retorna token JWT",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "400", description = "Correo o contrasena ausentes o con formato invalido",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Credenciales incorrectas o cuenta inactiva",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
    @Operation(
            summary = "Obtener perfil autenticado",
            description = "Retorna los datos del usuario autenticado segun el token Bearer enviado"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil del usuario autenticado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = UsuarioAuthDto.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado (token ausente, invalido o expirado)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<UsuarioAuthDto> me(Authentication authentication) {
        UsuarioAuthDto usuario = authService.obtenerUsuarioActual(authentication.getName());
        return ResponseEntity.ok(usuario);
    }

    @PostMapping("/refresh")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
    @Operation(
            summary = "Renovar token JWT",
            description = "Verifica que el usuario autenticado siga activo y emite un nuevo token JWT"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Nuevo token JWT emitido",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "401", description = "Token invalido o cuenta inactiva",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<AuthResponse> refresh(Authentication authentication) {
        AuthResponse response = authService.renovarToken(authentication.getName());
        return ResponseEntity.ok(response);
    }
}
