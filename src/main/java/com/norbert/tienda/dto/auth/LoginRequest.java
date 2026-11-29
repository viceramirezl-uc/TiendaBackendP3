package com.norbert.tienda.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credenciales de inicio de sesion")
public record LoginRequest(
        @Schema(example = "cliente@norbert.cl")
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El formato del correo no es valido")
        String correo,

        @Schema(example = "Cliente123!")
        @NotBlank(message = "La contrasena es obligatoria")
        String contrasena
) {
}
