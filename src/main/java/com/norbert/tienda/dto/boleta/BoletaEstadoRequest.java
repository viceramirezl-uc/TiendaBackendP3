package com.norbert.tienda.dto.boleta;

import com.norbert.tienda.model.EstadoBoleta;
import jakarta.validation.constraints.NotNull;

public record BoletaEstadoRequest(
        @NotNull(message = "El estado de la boleta es obligatorio")
        EstadoBoleta estado
) {
}
