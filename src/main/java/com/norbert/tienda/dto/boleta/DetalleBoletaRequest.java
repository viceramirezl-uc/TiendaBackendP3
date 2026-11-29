package com.norbert.tienda.dto.boleta;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Linea de producto dentro de una boleta")
public record DetalleBoletaRequest(
        @Schema(example = "1")
        @NotNull(message = "El ID del producto es obligatorio")
        Long productoId,

        @Schema(description = "Minimo 1", example = "2")
        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser al menos 1")
        Integer cantidad
) {
}
