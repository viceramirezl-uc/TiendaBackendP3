package com.norbert.tienda.service;

import com.norbert.tienda.dto.auth.AuthResponse;
import com.norbert.tienda.dto.auth.LoginRequest;
import com.norbert.tienda.dto.auth.RegisterRequest;
import com.norbert.tienda.dto.auth.UsuarioAuthDto;
import com.norbert.tienda.exception.ConflictException;
import com.norbert.tienda.exception.ResourceNotFoundException;
import com.norbert.tienda.model.Rol;
import com.norbert.tienda.model.Usuario;
import com.norbert.tienda.repository.UsuarioRepository;
import com.norbert.tienda.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse registrar(RegisterRequest request) {
        String correoNormalizado = normalizarCorreo(request.correo());
        if (usuarioRepository.existsByCorreoIgnoreCase(correoNormalizado)) {
            throw new ConflictException("Ya existe un usuario registrado con el correo proporcionado");
        }

        String runNormalizado = normalizarOpcional(request.run());
        if (runNormalizado != null && usuarioRepository.existsByRun(runNormalizado)) {
            throw new ConflictException("Ya existe un usuario registrado con el RUN proporcionado");
        }

        Usuario nuevoUsuario = Usuario.builder()
                .run(runNormalizado)
                .nombre(request.nombre().trim())
                .apellido(request.apellido().trim())
                .correo(correoNormalizado)
                .contrasena(passwordEncoder.encode(request.contrasena()))
                .direccion(normalizarOpcional(request.direccion()))
                .rol(Rol.CLIENTE)
                .activo(true)
                .build();

        Usuario guardado = usuarioRepository.save(nuevoUsuario);
        String token = jwtService.generarToken(guardado);
        return AuthResponse.bearer(token, jwtService.getExpirationMs(), UsuarioAuthDto.from(guardado));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String correoNormalizado = normalizarCorreo(request.correo());

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(correoNormalizado, request.contrasena())
        );

        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correoNormalizado)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        String token = jwtService.generarToken(usuario);
        return AuthResponse.bearer(token, jwtService.getExpirationMs(), UsuarioAuthDto.from(usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioAuthDto obtenerUsuarioActual(String correo) {
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(normalizarCorreo(correo))
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado"));
        return UsuarioAuthDto.from(usuario);
    }

    @Transactional(readOnly = true)
    public AuthResponse renovarToken(String correo) {
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(normalizarCorreo(correo))
                .orElseThrow(() -> new DisabledException("La cuenta de usuario no se encuentra disponible"));

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new DisabledException("La cuenta de usuario se encuentra inactiva");
        }

        String nuevoToken = jwtService.generarToken(usuario);
        return AuthResponse.bearer(nuevoToken, jwtService.getExpirationMs(), UsuarioAuthDto.from(usuario));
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
