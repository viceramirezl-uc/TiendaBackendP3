package com.norbert.tienda.dto.usuario;

import io.swagger.v3.oas.annotations.media.Schema;
import com.norbert.tienda.model.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para que un administrador actualice un usuario")
public record UsuarioUpdateRequest(
        @Schema(description = "Opcional", example = "12.222.222-2")
        @Size(max = 20, message = "El RUN no puede superar los 20 caracteres")
        String run,

        @Schema(example = "Camila")
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,

        @Schema(example = "Vendedora")
        @NotBlank(message = "El apellido es obligatorio")
        @Size(max = 100, message = "El apellido no puede superar los 100 caracteres")
        String apellido,

        @Schema(example = "vendedor@norbert.cl")
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El formato del correo no es valido")
        @Size(max = 150, message = "El correo no puede superar los 150 caracteres")
        String correo,

        @Schema(description = "Opcional: si se omite o va vacia no se cambia", example = "NuevaClave123!")
        @Size(max = 100, message = "La contrasena no puede superar los 100 caracteres")
        String contrasena,

        @Schema(description = "Opcional", example = "Av. Apoquindo 2500, Las Condes")
        @Size(max = 255, message = "La direccion no puede superar los 255 caracteres")
        String direccion,

        @Schema(description = "ADMINISTRADOR, VENDEDOR o CLIENTE", example = "VENDEDOR")
        @NotNull(message = "El rol es obligatorio")
        Rol rol,

        @Schema(example = "true")
        @NotNull(message = "El estado activo es obligatorio")
        Boolean activo
) {
}
