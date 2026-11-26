package com.norbert.tienda.controller;

import com.norbert.tienda.config.OpenApiConfig;
import com.norbert.tienda.dto.categoria.CategoriaRequest;
import com.norbert.tienda.dto.categoria.CategoriaResponse;
import com.norbert.tienda.service.CategoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categorias")
@RequiredArgsConstructor
@Tag(name = "Categorías", description = "Consulta publica y administracion de categorias del catalogo")
public class CategoriaController {

    private final CategoriaService categoriaService;

    @GetMapping
    @Operation(
            summary = "Listar categorias",
            description = "Retorna todas las categorias o solo las activas si soloActivas=true"
    )
    public ResponseEntity<List<CategoriaResponse>> listar(
            @RequestParam(required = false) Boolean soloActivas
    ) {
        return ResponseEntity.ok(categoriaService.listar(soloActivas));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Obtener categoria por ID",
            description = "Retorna el detalle de una categoria existente"
    )
    public ResponseEntity<CategoriaResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(categoriaService.obtenerPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
    @Operation(
            summary = "Crear categoria",
            description = "Crea una nueva categoria (solo ADMINISTRADOR)"
    )
    public ResponseEntity<CategoriaResponse> crear(@Valid @RequestBody CategoriaRequest request) {
        CategoriaResponse creada = categoriaService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
    @Operation(
            summary = "Actualizar categoria",
            description = "Actualiza una categoria existente (solo ADMINISTRADOR)"
    )
    public ResponseEntity<CategoriaResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody CategoriaRequest request
    ) {
        return ResponseEntity.ok(categoriaService.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
    @Operation(
            summary = "Eliminar categoria",
            description = "Elimina fisicamente una categoria si no tiene productos asociados (solo ADMINISTRADOR)"
    )
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        categoriaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
