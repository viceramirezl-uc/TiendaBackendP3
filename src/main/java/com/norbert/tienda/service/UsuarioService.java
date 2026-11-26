package com.norbert.tienda.service;

import com.norbert.tienda.dto.usuario.UsuarioCreateRequest;
import com.norbert.tienda.dto.usuario.UsuarioResponse;
import com.norbert.tienda.dto.usuario.UsuarioUpdateRequest;
import com.norbert.tienda.exception.BusinessException;
import com.norbert.tienda.exception.ConflictException;
import com.norbert.tienda.exception.ResourceNotFoundException;
import com.norbert.tienda.model.Rol;
import com.norbert.tienda.model.Usuario;
import com.norbert.tienda.repository.BoletaRepository;
import com.norbert.tienda.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final BoletaRepository boletaRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream()
                .map(UsuarioResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPorId(Long id) {
        Usuario usuario = buscarPorIdOError(id);
        return UsuarioResponse.from(usuario);
    }

    @Transactional
    public UsuarioResponse crear(UsuarioCreateRequest request) {
        String correoNormalizado = normalizarCorreo(request.correo());
        if (usuarioRepository.existsByCorreoIgnoreCase(correoNormalizado)) {
            throw new ConflictException("Ya existe un usuario registrado con el correo proporcionado");
        }

        String runNormalizado = normalizarOpcional(request.run());
        if (runNormalizado != null && usuarioRepository.existsByRun(runNormalizado)) {
            throw new ConflictException("Ya existe un usuario registrado con el RUN proporcionado");
        }

        Usuario nuevo = Usuario.builder()
                .run(runNormalizado)
                .nombre(request.nombre().trim())
                .apellido(request.apellido().trim())
                .correo(correoNormalizado)
                .contrasena(passwordEncoder.encode(request.contrasena()))
                .direccion(normalizarOpcional(request.direccion()))
                .rol(request.rol())
                .activo(request.activo() != null ? request.activo() : true)
                .build();

        Usuario guardado = usuarioRepository.saveAndFlush(nuevo);
        return UsuarioResponse.from(guardado);
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioUpdateRequest request, String correoAutenticado) {
        Usuario usuario = buscarPorIdOError(id);
        String correoAuthNormalizado = normalizarCorreo(correoAutenticado);

        if (usuario.getCorreo().equalsIgnoreCase(correoAuthNormalizado)) {
            if (!Boolean.TRUE.equals(request.activo())) {
                throw new BusinessException("No puede desactivar su propia cuenta de administrador");
            }
            if (request.rol() != Rol.ADMINISTRADOR) {
                throw new BusinessException("No puede cambiar su propio rol fuera de ADMINISTRADOR");
            }
        }

        String correoNormalizado = normalizarCorreo(request.correo());
        if (usuarioRepository.existsByCorreoIgnoreCaseAndIdNot(correoNormalizado, id)) {
            throw new ConflictException("Ya existe otro usuario registrado con el correo proporcionado");
        }

        String runNormalizado = normalizarOpcional(request.run());
        if (runNormalizado != null && usuarioRepository.existsByRunAndIdNot(runNormalizado, id)) {
            throw new ConflictException("Ya existe otro usuario registrado con el RUN proporcionado");
        }

        if (request.contrasena() != null && !request.contrasena().isBlank()) {
            if (request.contrasena().length() < 6 || request.contrasena().length() > 100) {
                throw new BusinessException("La contrasena debe tener entre 6 y 100 caracteres");
            }
            usuario.setContrasena(passwordEncoder.encode(request.contrasena()));
        }

        usuario.setRun(runNormalizado);
        usuario.setNombre(request.nombre().trim());
        usuario.setApellido(request.apellido().trim());
        usuario.setCorreo(correoNormalizado);
        usuario.setDireccion(normalizarOpcional(request.direccion()));
        usuario.setRol(request.rol());
        usuario.setActivo(request.activo());

        Usuario actualizado = usuarioRepository.save(usuario);
        return UsuarioResponse.from(actualizado);
    }

    @Transactional
    public void eliminar(Long id, String correoAutenticado) {
        Usuario usuario = buscarPorIdOError(id);
        String correoAuthNormalizado = normalizarCorreo(correoAutenticado);

        if (usuario.getCorreo().equalsIgnoreCase(correoAuthNormalizado)) {
            throw new BusinessException("No puede eliminar su propia cuenta de administrador");
        }

        if (boletaRepository.existsByUsuarioId(id)) {
            usuario.setActivo(false);
            usuarioRepository.save(usuario);
        } else {
            usuarioRepository.delete(usuario);
        }
    }

    private Usuario buscarPorIdOError(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + id));
    }

    private String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
