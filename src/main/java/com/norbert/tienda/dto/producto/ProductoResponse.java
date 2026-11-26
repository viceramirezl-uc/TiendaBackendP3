package com.norbert.tienda.dto.producto;

import com.norbert.tienda.model.Producto;

import java.math.BigDecimal;

public record ProductoResponse(
        Long id,
        String nombre,
        String marca,
        String descripcion,
        BigDecimal precio,
        Integer stock,
        boolean disponible,
        String imagenUrl,
        Boolean activo,
        Long categoriaId,
        String categoriaNombre
) {

    public static ProductoResponse from(Producto producto) {
        boolean disponible = Boolean.TRUE.equals(producto.getActivo())
                && producto.getStock() != null
                && producto.getStock() > 0;

        return new ProductoResponse(
                producto.getId(),
                producto.getNombre(),
                producto.getMarca(),
                producto.getDescripcion(),
                producto.getPrecio(),
                producto.getStock(),
                disponible,
                producto.getImagenUrl(),
                producto.getActivo(),
                producto.getCategoria().getId(),
                producto.getCategoria().getNombre()
        );
    }
}
