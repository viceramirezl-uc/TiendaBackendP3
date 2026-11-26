package com.norbert.tienda.dto.boleta;

import com.norbert.tienda.model.Boleta;
import com.norbert.tienda.model.EstadoBoleta;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BoletaResponse(
        Long id,
        String numeroBoleta,
        Long usuarioId,
        String usuarioCorreo,
        LocalDateTime fechaEmision,
        BigDecimal total,
        EstadoBoleta estado,
        String nombreCliente,
        String apellidosCliente,
        String correoCliente,
        String calle,
        String departamento,
        String region,
        String comuna,
        String indicaciones,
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
