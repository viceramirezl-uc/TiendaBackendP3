package com.norbert.tienda.repository;

import com.norbert.tienda.model.Rol;
import com.norbert.tienda.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByRun(String run);

    List<Usuario> findByRol(Rol rol);

    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Long id);

    boolean existsByRunAndIdNot(String run, Long id);

    long countByActivoTrue();
}
