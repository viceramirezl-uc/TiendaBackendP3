package com.norbert.tienda.dto.producto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.norbert.tienda.model.Producto;

import java.math.BigDecimal;

@Schema(description = "Producto del catalogo")
public record ProductoResponse(
        @Schema(example = "1")
        Long id,
        @Schema(example = "Labial Mate Velvet")
        String nombre,
        @Schema(example = "Norbert Beauty")
        String marca,
        @Schema(example = "Labial de textura aterciopelada con pigmentacion intensa")
        String descripcion,
        @Schema(example = "4999.00")
        BigDecimal precio,
        @Schema(example = "25")
        Integer stock,
        @Schema(description = "true si esta activo y tiene stock", example = "true")
        boolean disponible,
        @Schema(example = "https://ejemplo.cl/img/labial-mate-velvet.jpg")
        String imagenUrl,
        @Schema(example = "true")
        Boolean activo,
        @Schema(example = "2")
        Long categoriaId,
        @Schema(example = "Labios")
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
