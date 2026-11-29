package com.norbert.tienda.dto.producto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Datos para crear o actualizar un producto")
public record ProductoRequest(
        @Schema(example = "Labial Mate Velvet")
        @NotBlank(message = "El nombre del producto es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
        String nombre,

        @Schema(example = "Norbert Beauty")
        @NotBlank(message = "La marca del producto es obligatoria")
        @Size(max = 100, message = "La marca no puede superar los 100 caracteres")
        String marca,

        @Schema(description = "Opcional", example = "Labial de textura aterciopelada con pigmentacion intensa")
        @Size(max = 500, message = "La descripcion no puede superar los 500 caracteres")
        String descripcion,

        @Schema(description = "Mayor o igual a 0.01", example = "4999.00")
        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0.01", message = "El precio debe ser mayor o igual a 0.01")
        BigDecimal precio,

        @Schema(description = "No puede ser negativo", example = "25")
        @NotNull(message = "El stock es obligatorio")
        @Min(value = 0, message = "El stock no puede ser negativo")
        Integer stock,

        @Schema(description = "Opcional", example = "https://ejemplo.cl/img/labial-mate-velvet.jpg")
        @Size(max = 500, message = "La URL de imagen no puede superar los 500 caracteres")
        String imagenUrl,

        @Schema(description = "Por defecto true", example = "true")
        Boolean activo,

        @Schema(description = "Debe existir", example = "2")
        @NotNull(message = "La categoria es obligatoria")
        Long categoriaId
) {
}
