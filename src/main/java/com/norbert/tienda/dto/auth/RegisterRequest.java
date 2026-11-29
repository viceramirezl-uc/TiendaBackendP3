package com.norbert.tienda.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para registrar un nuevo cliente")
public record RegisterRequest(
        @Schema(description = "Opcional", example = "14.444.444-4")
        @Size(max = 20, message = "El RUN no puede superar los 20 caracteres")
        String run,

        @Schema(example = "Valentina")
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,

        @Schema(example = "Rojas")
        @NotBlank(message = "El apellido es obligatorio")
        @Size(max = 100, message = "El apellido no puede superar los 100 caracteres")
        String apellido,

        @Schema(example = "valentina.rojas@correo.cl")
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El formato del correo no es valido")
        @Size(max = 150, message = "El correo no puede superar los 150 caracteres")
        String correo,

        @Schema(description = "Entre 6 y 100 caracteres", example = "Clave123!")
        @NotBlank(message = "La contrasena es obligatoria")
        @Size(min = 6, max = 100, message = "La contrasena debe tener entre 6 y 100 caracteres")
        String contrasena,

        @Schema(description = "Opcional", example = "Av. Irarrazaval 3400, Nunoa")
        @Size(max = 255, message = "La direccion no puede superar los 255 caracteres")
        String direccion
) {
}
