package com.norbert.tienda.service;

import com.norbert.tienda.dto.dashboard.DashboardResumenDto;
import com.norbert.tienda.model.Boleta;
import com.norbert.tienda.model.Categoria;
import com.norbert.tienda.model.EstadoBoleta;
import com.norbert.tienda.model.Producto;
import com.norbert.tienda.model.Usuario;
import com.norbert.tienda.repository.BoletaRepository;
import com.norbert.tienda.repository.CategoriaRepository;
import com.norbert.tienda.repository.ProductoRepository;
import com.norbert.tienda.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final BoletaRepository boletaRepository;
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public DashboardResumenDto obtenerResumen() {
        List<Boleta> boletas = boletaRepository.findAll();
        List<Producto> productos = productoRepository.findAll();
        List<Categoria> categorias = categoriaRepository.findAll();
        List<Usuario> usuarios = usuarioRepository.findAll();

        long totalOrdenes = boletas.size();

        BigDecimal ventasNetas = boletas.stream()
                .filter(b -> b.getEstado() != EstadoBoleta.CANCELADA)
                .map(b -> b.getTotal() != null ? b.getTotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalProductos = productos.size();
        long productosStockBajo = productos.stream()
                .filter(p -> Boolean.TRUE.equals(p.getActivo())
                        && p.getStock() != null
                        && p.getStock() > 0
                        && p.getStock() <= 5)
                .count();
        long productosAgotados = productos.stream()
                .filter(p -> p.getStock() == null || p.getStock() <= 0)
                .count();

        long totalCategorias = categorias.size();
        long categoriasActivas = categorias.stream()
                .filter(c -> Boolean.TRUE.equals(c.getActiva()))
                .count();

        long totalUsuarios = usuarios.size();
        long usuariosActivos = usuarios.stream()
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .count();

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
