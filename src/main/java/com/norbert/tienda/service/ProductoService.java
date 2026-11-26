package com.norbert.tienda.service;

import com.norbert.tienda.dto.producto.ProductoRequest;
import com.norbert.tienda.dto.producto.ProductoResponse;
import com.norbert.tienda.exception.ResourceNotFoundException;
import com.norbert.tienda.model.Categoria;
import com.norbert.tienda.model.Producto;
import com.norbert.tienda.repository.CategoriaRepository;
import com.norbert.tienda.repository.DetalleBoletaRepository;
import com.norbert.tienda.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final DetalleBoletaRepository detalleBoletaRepository;

    @Transactional(readOnly = true)
    public List<ProductoResponse> listar(Long categoriaId, String buscar, Boolean soloActivos) {
        List<Producto> base;
        if (categoriaId != null && Boolean.TRUE.equals(soloActivos)) {
            base = productoRepository.findByCategoriaIdAndActivoTrue(categoriaId);
        } else if (categoriaId != null) {
            base = productoRepository.findByCategoriaId(categoriaId);
        } else if (Boolean.TRUE.equals(soloActivos)) {
            base = productoRepository.findByActivoTrue();
        } else {
            base = productoRepository.findAll();
        }

        String termino = normalizarOpcional(buscar);
        if (termino != null) {
            String terminoLower = termino.toLowerCase(Locale.ROOT);
            base = base.stream()
                    .filter(producto -> contieneIgnorandoMayusculas(producto.getNombre(), terminoLower)
                            || contieneIgnorandoMayusculas(producto.getMarca(), terminoLower))
                    .toList();
        }

        return base.stream()
                .map(ProductoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtenerPorId(Long id) {
        Producto producto = buscarPorIdOError(id);
        return ProductoResponse.from(producto);
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest request) {
        Categoria categoria = buscarCategoriaOError(request.categoriaId());

        Producto nuevo = Producto.builder()
                .nombre(request.nombre().trim())
                .marca(request.marca().trim())
                .descripcion(normalizarOpcional(request.descripcion()))
                .precio(request.precio())
                .stock(request.stock())
                .imagenUrl(normalizarOpcional(request.imagenUrl()))
                .activo(request.activo() != null ? request.activo() : true)
                .categoria(categoria)
                .build();

        Producto guardado = productoRepository.save(nuevo);
        return ProductoResponse.from(guardado);
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest request) {
        Producto producto = buscarPorIdOError(id);
        Categoria categoria = buscarCategoriaOError(request.categoriaId());

        producto.setNombre(request.nombre().trim());
        producto.setMarca(request.marca().trim());
        producto.setDescripcion(normalizarOpcional(request.descripcion()));
        producto.setPrecio(request.precio());
        producto.setStock(request.stock());
        producto.setImagenUrl(normalizarOpcional(request.imagenUrl()));
        if (request.activo() != null) {
            producto.setActivo(request.activo());
        }
        producto.setCategoria(categoria);

        Producto actualizado = productoRepository.save(producto);
        return ProductoResponse.from(actualizado);
    }

    @Transactional
    public void eliminar(Long id) {
        Producto producto = buscarPorIdOError(id);
        if (detalleBoletaRepository.existsByProductoId(id)) {
            producto.setActivo(false);
            productoRepository.save(producto);
        } else {
            productoRepository.delete(producto);
        }
    }

    private Producto buscarPorIdOError(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + id));
    }

    private Categoria buscarCategoriaOError(Long categoriaId) {
        return categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria no encontrada con id: " + categoriaId));
    }

    private boolean contieneIgnorandoMayusculas(String texto, String terminoLower) {
        return texto != null && texto.toLowerCase(Locale.ROOT).contains(terminoLower);
    }

    private String normalizarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
