package com.norbert.tienda.repository;

import com.norbert.tienda.model.Boleta;
import com.norbert.tienda.model.EstadoBoleta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BoletaRepository extends JpaRepository<Boleta, Long> {

    List<Boleta> findByUsuarioIdOrderByFechaEmisionDesc(Long usuarioId);

    List<Boleta> findAllByOrderByFechaEmisionDesc();

    Optional<Boleta> findByNumeroBoleta(String numeroBoleta);

    boolean existsByUsuarioId(Long usuarioId);

    List<Boleta> findByEstadoOrderByFechaEmisionDesc(EstadoBoleta estado);
}
