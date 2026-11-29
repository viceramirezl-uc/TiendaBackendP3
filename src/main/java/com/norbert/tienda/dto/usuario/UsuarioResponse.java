package com.norbert.tienda.dto.usuario;

import io.swagger.v3.oas.annotations.media.Schema;
import com.norbert.tienda.model.Rol;
import com.norbert.tienda.model.Usuario;

import java.time.LocalDateTime;

@Schema(description = "Usuario del sistema (sin contrasena)")
public record UsuarioResponse(
        @Schema(example = "2")
        Long id,
        @Schema(example = "12.222.222-2")
        String run,
        @Schema(example = "Camila")
        String nombre,
        @Schema(example = "Vendedora")
        String apellido,
        @Schema(example = "vendedor@norbert.cl")
        String correo,
        @Schema(example = "Av. Apoquindo 2500, Las Condes")
        String direccion,
        @Schema(description = "ADMINISTRADOR, VENDEDOR o CLIENTE", example = "VENDEDOR")
        Rol rol,
        @Schema(example = "true")
        Boolean activo,
        @Schema(example = "2026-11-01T10:00:00")
        LocalDateTime fechaCreacion
) {

    public static UsuarioResponse from(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getRun(),
                usuario.getNombre(),
                usuario.getApellido(),
                usuario.getCorreo(),
                usuario.getDireccion(),
                usuario.getRol(),
                usuario.getActivo(),
                usuario.getFechaCreacion()
        );
    }
}
