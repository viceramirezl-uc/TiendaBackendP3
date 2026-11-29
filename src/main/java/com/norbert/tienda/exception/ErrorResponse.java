package com.norbert.tienda.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

@Schema(description = "Formato estandar de error devuelto por la API (400, 401, 403, 404, 409, 500)")
public record ErrorResponse(
        @Schema(example = "2026-11-28T15:30:00Z", description = "Momento en que ocurrio el error")
        Instant timestamp,
        @Schema(example = "400", description = "Codigo HTTP")
        int status,
        @Schema(example = "Bad Request", description = "Texto estandar del codigo HTTP")
        String error,
        @Schema(example = "Error de validacion en los datos enviados", description = "Mensaje descriptivo")
        String message,
        @Schema(example = "/api/v1/productos", description = "Ruta que genero el error")
        String path,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(example = "{\"nombre\": \"El nombre del producto es obligatorio\"}",
                description = "Detalle por campo (solo en errores de validacion 400)")
        Map<String, String> validationErrors
) {

    public static ErrorResponse of(int status, String error, String message, String path) {
        return new ErrorResponse(Instant.now(), status, error, message, path, null);
    }

    public static ErrorResponse ofValidation(
            int status,
            String error,
            String message,
            String path,
            Map<String, String> validationErrors
    ) {
        return new ErrorResponse(Instant.now(), status, error, message, path, validationErrors);
    }
}
