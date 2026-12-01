package com.norbert.tienda.controller;

import com.norbert.tienda.config.OpenApiConfig;
import com.norbert.tienda.dto.dashboard.DashboardResumenDto;
import com.norbert.tienda.exception.ErrorResponse;
import com.norbert.tienda.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
@Tag(name = "Dashboard", description = "Metricas resumidas de gestion (solo ADMINISTRADOR)")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/resumen")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            summary = "Obtener resumen del dashboard",
            description = "Retorna metricas consolidadas de ordenes, ventas netas (excluyendo boletas canceladas), stock de productos activos, categorias y usuarios"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resumen del dashboard",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = DashboardResumenDto.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado (token ausente, invalido o expirado)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMINISTRADOR",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<DashboardResumenDto> obtenerResumen() {
        return ResponseEntity.ok(dashboardService.obtenerResumen());
    }
}
