package com.norbert.tienda.dto.boleta;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Datos de despacho y productos para generar una boleta")
public record BoletaCreateRequest(
        @Schema(example = "Valentina")
        @NotBlank(message = "El nombre del cliente es obligatorio")
        @Size(max = 100, message = "El nombre del cliente no puede superar los 100 caracteres")
        String nombreCliente,

        @Schema(example = "Rojas Soto")
        @NotBlank(message = "Los apellidos del cliente son obligatorios")
        @Size(max = 100, message = "Los apellidos del cliente no pueden superar los 100 caracteres")
        String apellidosCliente,

        @Schema(example = "valentina.rojas@correo.cl")
        @NotBlank(message = "El correo del cliente es obligatorio")
        @Email(message = "El formato del correo del cliente no es valido")
        @Size(max = 150, message = "El correo del cliente no puede superar los 150 caracteres")
        String correoCliente,

        @Schema(example = "Av. Irarrazaval 3400")
        @NotBlank(message = "La calle es obligatoria")
        @Size(max = 200, message = "La calle no puede superar los 200 caracteres")
        String calle,

        @Schema(description = "Opcional", example = "Depto 501")
        @Size(max = 100, message = "El departamento no puede superar los 100 caracteres")
        String departamento,

        @Schema(example = "Metropolitana de Santiago")
        @NotBlank(message = "La region es obligatoria")
        @Size(max = 100, message = "La region no puede superar los 100 caracteres")
        String region,

        @Schema(example = "Nunoa")
        @NotBlank(message = "La comuna es obligatoria")
        @Size(max = 100, message = "La comuna no puede superar los 100 caracteres")
        String comuna,

        @Schema(description = "Opcional", example = "Dejar en conserjeria")
        @Size(max = 500, message = "Las indicaciones no pueden superar los 500 caracteres")
        String indicaciones,

        @Schema(description = "Productos a comprar (minimo 1)")
        @NotEmpty(message = "La boleta debe contener al menos un producto")
        @Valid
        List<DetalleBoletaRequest> items
) {
}
