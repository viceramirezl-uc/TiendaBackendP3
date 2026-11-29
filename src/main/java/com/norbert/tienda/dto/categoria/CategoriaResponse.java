package com.norbert.tienda.dto.categoria;

import io.swagger.v3.oas.annotations.media.Schema;
import com.norbert.tienda.model.Categoria;

@Schema(description = "Categoria del catalogo")
public record CategoriaResponse(
        @Schema(example = "1")
        Long id,
        @Schema(example = "Rostro")
        String nombre,
        @Schema(example = "Bases, correctores, polvos, rubores e iluminadores")
        String descripcion,
        @Schema(example = "true")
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
