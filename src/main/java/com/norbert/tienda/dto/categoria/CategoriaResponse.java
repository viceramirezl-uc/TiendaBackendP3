package com.norbert.tienda.dto.categoria;

import com.norbert.tienda.model.Categoria;

public record CategoriaResponse(
        Long id,
        String nombre,
        String descripcion,
        Boolean activa
) {

    public static CategoriaResponse from(Categoria categoria) {
        return new CategoriaResponse(
                categoria.getId(),
                categoria.getNombre(),
                categoria.getDescripcion(),
                categoria.getActiva()
        );
    }
}
