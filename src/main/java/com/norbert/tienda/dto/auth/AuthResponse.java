package com.norbert.tienda.dto.auth;

public record AuthResponse(
        String token,
        String tipo,
        long expiraEnMs,
        UsuarioAuthDto usuario
) {

    public static AuthResponse bearer(String token, long expiraEnMs, UsuarioAuthDto usuario) {
        return new AuthResponse(token, "Bearer", expiraEnMs, usuario);
    }
}
