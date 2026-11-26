package com.norbert.tienda.dto.boleta;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BoletaCreateRequest(
        @NotBlank(message = "El nombre del cliente es obligatorio")
        @Size(max = 100, message = "El nombre del cliente no puede superar los 100 caracteres")
        String nombreCliente,

        @NotBlank(message = "Los apellidos del cliente son obligatorios")
        @Size(max = 100, message = "Los apellidos del cliente no pueden superar los 100 caracteres")
        String apellidosCliente,

        @NotBlank(message = "El correo del cliente es obligatorio")
        @Email(message = "El formato del correo del cliente no es valido")
        @Size(max = 150, message = "El correo del cliente no puede superar los 150 caracteres")
        String correoCliente,

        @NotBlank(message = "La calle es obligatoria")
        @Size(max = 200, message = "La calle no puede superar los 200 caracteres")
        String calle,

        @Size(max = 100, message = "El departamento no puede superar los 100 caracteres")
        String departamento,

        @NotBlank(message = "La region es obligatoria")
        @Size(max = 100, message = "La region no puede superar los 100 caracteres")
        String region,

        @NotBlank(message = "La comuna es obligatoria")
        @Size(max = 100, message = "La comuna no puede superar los 100 caracteres")
        String comuna,

        @Size(max = 500, message = "Las indicaciones no pueden superar los 500 caracteres")
        String indicaciones,

        @NotEmpty(message = "La boleta debe contener al menos un producto")
        @Valid
        List<DetalleBoletaRequest> items
) {
}
