package com.norbert.tienda.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import com.norbert.tienda.model.Rol;
import com.norbert.tienda.model.Usuario;

@Schema(description = "Datos publicos del usuario autenticado")
public record UsuarioAuthDto(
        @Schema(example = "3")
        Long id,
        @Schema(example = "13.333.333-3")
        String run,
        @Schema(example = "Valentina")
        String nombre,
        @Schema(example = "Cliente")
        String apellido,
        @Schema(example = "cliente@norbert.cl")
        String correo,
        @Schema(example = "Av. Irarrazaval 3400, Nunoa")
        String direccion,
        @Schema(description = "ADMINISTRADOR, VENDEDOR o CLIENTE", example = "CLIENTE")
        Rol rol,
        @Schema(example = "true")
        Boolean activo
) {

    public static UsuarioAuthDto from(Usuario usuario) {
        return new UsuarioAuthDto(
                usuario.getId(),
                usuario.getRun(),
                usuario.getNombre(),
                usuario.getApellido(),
                usuario.getCorreo(),
                usuario.getDireccion(),
                usuario.getRol(),
                usuario.getActivo()
        );
    }
}
