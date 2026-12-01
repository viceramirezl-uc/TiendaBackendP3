package com.norbert.tienda.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResumenDto {

    private long totalOrdenes;
    private BigDecimal ventasNetas;
    private long totalProductos;
    private long productosStockBajo;
    private long productosAgotados;
    private long totalCategorias;
    private long categoriasActivas;
    private long totalUsuarios;
    private long usuariosActivos;
}
