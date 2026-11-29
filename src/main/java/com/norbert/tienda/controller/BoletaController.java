package com.norbert.tienda.controller;

import com.norbert.tienda.config.OpenApiConfig;
import com.norbert.tienda.dto.boleta.BoletaCreateRequest;
import com.norbert.tienda.dto.boleta.BoletaEstadoRequest;
import com.norbert.tienda.dto.boleta.BoletaResponse;
import com.norbert.tienda.model.EstadoBoleta;
import com.norbert.tienda.exception.ErrorResponse;
import com.norbert.tienda.service.BoletaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/boletas")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
@Tag(name = "Boletas", description = "Generacion de compras transaccionales, consulta de ordenes y gestion de estados")
public class BoletaController {

    private final BoletaService boletaService;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Crear boleta de compra",
            description = "Genera una boleta asociada al usuario autenticado, consolida productos repetidos, valida y descuenta stock atomicamente"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Boleta creada y stock descontado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = BoletaResponse.class))),
            @ApiResponse(responseCode = "400", description = "Datos invalidos, producto inactivo o stock insuficiente",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado (token ausente, invalido o expirado)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Alguno de los productos no existe",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<BoletaResponse> crear(
            @Valid @RequestBody BoletaCreateRequest request,
            Authentication authentication
    ) {
        BoletaResponse creada = boletaService.crearBoleta(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @GetMapping("/mis-boletas")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Listar mis boletas",
            description = "Retorna las boletas pertenecientes al usuario autenticado ordenadas por fecha de emision descendente"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Boletas del usuario autenticado",
                    content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = BoletaResponse.class)))),
            @ApiResponse(responseCode = "401", description = "No autenticado (token ausente, invalido o expirado)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<List<BoletaResponse>> listarMisBoletas(Authentication authentication) {
        return ResponseEntity.ok(boletaService.listarMisBoletas(authentication.getName()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'VENDEDOR')")
    @Operation(
            summary = "Listar todas las boletas",
            description = "Retorna el listado global de boletas con filtro opcional por estado (ADMINISTRADOR y VENDEDOR)"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado global de boletas (filtro opcional por estado)",
                    content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = BoletaResponse.class)))),
            @ApiResponse(responseCode = "401", description = "No autenticado (token ausente, invalido o expirado)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMINISTRADOR o VENDEDOR",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<List<BoletaResponse>> listarTodas(
            @RequestParam(required = false) EstadoBoleta estado
    ) {
        return ResponseEntity.ok(boletaService.listarTodas(estado));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Obtener boleta por ID",
            description = "Retorna el detalle de una boleta. Un CLIENTE solo puede consultar sus propias boletas; ADMINISTRADOR y VENDEDOR pueden ver cualquiera"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Detalle de la boleta",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = BoletaResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado (token ausente, invalido o expirado)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Un CLIENTE no puede ver boletas de otro usuario",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Boleta no encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<BoletaResponse> obtenerPorId(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(boletaService.obtenerPorId(id, authentication.getName()));
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            summary = "Actualizar estado de boleta",
            description = "Cambia el estado de una boleta y repone el stock si pasa a CANCELADA (solo ADMINISTRADOR)"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = BoletaResponse.class))),
            @ApiResponse(responseCode = "400", description = "Estado ausente o invalido, o boleta ya CANCELADA",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado (token ausente, invalido o expirado)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMINISTRADOR",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Boleta no encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<BoletaResponse> actualizarEstado(
            @PathVariable Long id,
            @Valid @RequestBody BoletaEstadoRequest request
    ) {
        return ResponseEntity.ok(boletaService.actualizarEstado(id, request.estado()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            summary = "Eliminar boleta",
            description = "Elimina una boleta y repone el stock si no estaba previamente CANCELADA (solo ADMINISTRADOR)"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Boleta eliminada (sin contenido)"),
            @ApiResponse(responseCode = "401", description = "No autenticado (token ausente, invalido o expirado)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMINISTRADOR",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Boleta no encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        boletaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
