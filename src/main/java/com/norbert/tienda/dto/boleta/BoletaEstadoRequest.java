package com.norbert.tienda.dto.boleta;

import io.swagger.v3.oas.annotations.media.Schema;
import com.norbert.tienda.model.EstadoBoleta;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Nuevo estado de la boleta")
public record BoletaEstadoRequest(
        @Schema(description = "PENDIENTE, PAGADA, ENVIADA, ENTREGADA o CANCELADA", example = "PAGADA")
        @NotNull(message = "El estado de la boleta es obligatorio")
        EstadoBoleta estado
) {
}
