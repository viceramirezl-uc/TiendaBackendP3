package com.norbert.tienda.repository;

import com.norbert.tienda.model.Boleta;
import com.norbert.tienda.model.EstadoBoleta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface BoletaRepository extends JpaRepository<Boleta, Long> {

    List<Boleta> findByUsuarioIdOrderByFechaEmisionDesc(Long usuarioId);

    List<Boleta> findAllByOrderByFechaEmisionDesc();

    Optional<Boleta> findByNumeroBoleta(String numeroBoleta);

    boolean existsByUsuarioId(Long usuarioId);

    List<Boleta> findByEstadoOrderByFechaEmisionDesc(EstadoBoleta estado);

    @Query("SELECT COALESCE(SUM(b.total), 0) FROM Boleta b WHERE b.estado <> :estado")
    BigDecimal sumarTotalPorEstadoDistinto(@Param("estado") EstadoBoleta estado);
}
