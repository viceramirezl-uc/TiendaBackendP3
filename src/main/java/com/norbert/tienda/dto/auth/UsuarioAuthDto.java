package com.norbert.tienda.dto.auth;

import com.norbert.tienda.model.Rol;
import com.norbert.tienda.model.Usuario;

public record UsuarioAuthDto(
        Long id,
        String run,
        String nombre,
        String apellido,
        String correo,
        String direccion,
        Rol rol,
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
