package com.norbert.tienda.dto.usuario;

import com.norbert.tienda.model.Rol;
import com.norbert.tienda.model.Usuario;

import java.time.LocalDateTime;

public record UsuarioResponse(
        Long id,
        String run,
        String nombre,
        String apellido,
        String correo,
        String direccion,
        Rol rol,
        Boolean activo,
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
