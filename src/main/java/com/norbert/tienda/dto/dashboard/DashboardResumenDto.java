package com.norbert.tienda.dto.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Metricas consolidadas del panel de administracion")
public class DashboardResumenDto {

    @Schema(description = "Cantidad total de boletas registradas (incluye todos los estados)", example = "24")
    private long totalOrdenes;

    @Schema(description = "Suma total de ventas netas en CLP excluyendo boletas en estado CANCELADA (escala decimal 2)", example = "189990.50")
    private BigDecimal ventasNetas;

    @Schema(description = "Cantidad total de productos registrados (activos e inactivos)", example = "12")
    private long totalProductos;

    @Schema(description = "Cantidad de productos activos con stock bajo (entre 1 y 5 unidades inclusive)", example = "3")
    private long productosStockBajo;

    @Schema(description = "Cantidad de productos activos agotados (stock menor o igual a 0)", example = "1")
    private long productosAgotados;

    @Schema(description = "Cantidad total de categorias registradas (activas e inactivas)", example = "5")
    private long totalCategorias;

    @Schema(description = "Cantidad de categorias activas", example = "4")
    private long categoriasActivas;

    @Schema(description = "Cantidad total de usuarios registrados (activos e inactivos)", example = "15")
    private long totalUsuarios;

    @Schema(description = "Cantidad de usuarios activos", example = "14")
    private long usuariosActivos;
}
