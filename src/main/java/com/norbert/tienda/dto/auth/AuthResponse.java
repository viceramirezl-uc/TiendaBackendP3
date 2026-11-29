package com.norbert.tienda.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Respuesta de autenticacion con token JWT")
public record AuthResponse(
        @Schema(description = "Token JWT para el header Authorization: Bearer", example = "eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiJjbGllbnRlQG5vcmJlcnQuY2wifQ.firma")
        String token,
        @Schema(example = "Bearer")
        String tipo,
        @Schema(description = "Duracion del token en milisegundos", example = "86400000")
        long expiraEnMs,
        @Schema(description = "Datos del usuario autenticado")
        UsuarioAuthDto usuario
) {

    public static AuthResponse bearer(String token, long expiraEnMs, UsuarioAuthDto usuario) {
        return new AuthResponse(token, "Bearer", expiraEnMs, usuario);
    }
}
