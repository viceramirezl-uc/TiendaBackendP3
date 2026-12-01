package com.norbert.tienda.service;

import com.norbert.tienda.dto.dashboard.DashboardResumenDto;
import com.norbert.tienda.model.EstadoBoleta;
import com.norbert.tienda.repository.BoletaRepository;
import com.norbert.tienda.repository.CategoriaRepository;
import com.norbert.tienda.repository.ProductoRepository;
import com.norbert.tienda.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final int STOCK_BAJO_MIN = 1;
    private static final int STOCK_BAJO_MAX = 5;

    private final BoletaRepository boletaRepository;
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public DashboardResumenDto obtenerResumen() {
        long totalOrdenes = boletaRepository.count();

        BigDecimal sumaVentas = boletaRepository.sumarTotalPorEstadoDistinto(EstadoBoleta.CANCELADA);
        BigDecimal ventasNetas = (sumaVentas != null ? sumaVentas : BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        long totalProductos = productoRepository.count();
        long productosStockBajo = productoRepository.countByActivoTrueAndStockBetween(STOCK_BAJO_MIN, STOCK_BAJO_MAX);
        long productosAgotados = productoRepository.countByActivoTrueAndStockLessThanEqual(0);

        long totalCategorias = categoriaRepository.count();
        long categoriasActivas = categoriaRepository.countByActivaTrue();

        long totalUsuarios = usuarioRepository.count();
        long usuariosActivos = usuarioRepository.countByActivoTrue();

        return DashboardResumenDto.builder()
                .totalOrdenes(totalOrdenes)
                .ventasNetas(ventasNetas)
                .totalProductos(totalProductos)
                .productosStockBajo(productosStockBajo)
                .productosAgotados(productosAgotados)
                .totalCategorias(totalCategorias)
                .categoriasActivas(categoriasActivas)
                .totalUsuarios(totalUsuarios)
                .usuariosActivos(usuariosActivos)
                .build();
    }
}
