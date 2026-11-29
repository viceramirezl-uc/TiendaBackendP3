package com.norbert.tienda.dto.boleta;

import io.swagger.v3.oas.annotations.media.Schema;
import com.norbert.tienda.model.Boleta;
import com.norbert.tienda.model.EstadoBoleta;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Boleta de compra con su detalle")
public record BoletaResponse(
        @Schema(example = "1")
        Long id,
        @Schema(example = "BOL-20261128-A1B2C3D4")
        String numeroBoleta,
        @Schema(example = "3")
        Long usuarioId,
        @Schema(example = "cliente@norbert.cl")
        String usuarioCorreo,
        @Schema(example = "2026-11-28T15:30:00")
        LocalDateTime fechaEmision,
        @Schema(example = "13998.00")
        BigDecimal total,
        @Schema(description = "PENDIENTE, PAGADA, ENVIADA, ENTREGADA o CANCELADA", example = "PENDIENTE")
        EstadoBoleta estado,
        @Schema(example = "Valentina")
        String nombreCliente,
        @Schema(example = "Rojas Soto")
        String apellidosCliente,
        @Schema(example = "valentina.rojas@correo.cl")
        String correoCliente,
        @Schema(example = "Av. Irarrazaval 3400")
        String calle,
        @Schema(example = "Depto 501")
        String departamento,
        @Schema(example = "Metropolitana de Santiago")
        String region,
        @Schema(example = "Nunoa")
        String comuna,
        @Schema(example = "Dejar en conserjeria")
        String indicaciones,
        @Schema(description = "Lineas de la boleta")
        List<DetalleBoletaResponse> detalles
) {

    public static BoletaResponse from(Boleta boleta) {
        List<DetalleBoletaResponse> detallesDto = boleta.getDetalles().stream()
                .map(DetalleBoletaResponse::from)
                .toList();

        return new BoletaResponse(
                boleta.getId(),
                boleta.getNumeroBoleta(),
                boleta.getUsuario().getId(),
                boleta.getUsuario().getCorreo(),
                boleta.getFechaEmision(),
                boleta.getTotal(),
                boleta.getEstado(),
                boleta.getNombreCliente(),
                boleta.getApellidosCliente(),
                boleta.getCorreoCliente(),
                boleta.getCalle(),
                boleta.getDepartamento(),
                boleta.getRegion(),
                boleta.getComuna(),
                boleta.getIndicaciones(),
                detallesDto
        );
    }
}
