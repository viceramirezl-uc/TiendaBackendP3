package com.norbert.tienda.dto.categoria;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para crear o actualizar una categoria")
public record CategoriaRequest(
        @Schema(example = "Rostro")
        @NotBlank(message = "El nombre de la categoria es obligatorio")
        @Size(max = 100, message = "El nombre de la categoria no puede superar los 100 caracteres")
        String nombre,

        @Schema(description = "Opcional", example = "Bases, correctores, polvos, rubores e iluminadores")
        @Size(max = 255, message = "La descripcion no puede superar los 255 caracteres")
        String descripcion,

        @Schema(description = "Por defecto true", example = "true")
        Boolean activa
) {
}
