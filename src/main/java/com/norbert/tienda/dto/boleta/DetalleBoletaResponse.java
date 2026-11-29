package com.norbert.tienda.dto.boleta;

import io.swagger.v3.oas.annotations.media.Schema;
import com.norbert.tienda.model.DetalleBoleta;

import java.math.BigDecimal;

@Schema(description = "Linea de detalle de una boleta")
public record DetalleBoletaResponse(
        @Schema(example = "1")
        Long id,
        @Schema(example = "1")
        Long productoId,
        @Schema(example = "Base Liquida Alta Cobertura")
        String productoNombre,
        @Schema(example = "2")
        Integer cantidad,
        @Schema(example = "6999.00")
        BigDecimal precioUnitario,
        @Schema(example = "13998.00")
        BigDecimal subtotal
) {

    public static DetalleBoletaResponse from(DetalleBoleta detalle) {
        return new DetalleBoletaResponse(
                detalle.getId(),
                detalle.getProducto().getId(),
                detalle.getProducto().getNombre(),
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getSubtotal()
        );
    }
}
