package com.norbert.tienda.dto.usuario;

import com.norbert.tienda.model.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioUpdateRequest(
        @Size(max = 20, message = "El RUN no puede superar los 20 caracteres")
        String run,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,

        @NotBlank(message = "El apellido es obligatorio")
        @Size(max = 100, message = "El apellido no puede superar los 100 caracteres")
        String apellido,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El formato del correo no es valido")
        @Size(max = 150, message = "El correo no puede superar los 150 caracteres")
        String correo,

        @Size(max = 100, message = "La contrasena no puede superar los 100 caracteres")
        String contrasena,

        @Size(max = 255, message = "La direccion no puede superar los 255 caracteres")
        String direccion,

        @NotNull(message = "El rol es obligatorio")
        Rol rol,

        @NotNull(message = "El estado activo es obligatorio")
        Boolean activo
) {
}
