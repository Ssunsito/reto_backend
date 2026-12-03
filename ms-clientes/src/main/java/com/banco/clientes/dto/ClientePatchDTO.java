package com.banco.clientes.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientePatchDTO {

    @Size(min = 1, max = 120, message = "El nombre debe tener entre 1 y 120 caracteres")
    private String nombre;

    @Size(min = 1, max = 20, message = "El género debe tener entre 1 y 20 caracteres")
    private String genero;

    @Min(value = 18, message = "El cliente debe ser mayor de edad (mínimo 18 años)")
    @Max(value = 120, message = "La edad máxima permitida es 120 años")
    private Integer edad;

    @Size(min = 5, max = 20, message = "La identificación debe tener entre 5 y 20 caracteres")
    private String identificacion;

    @Size(min = 1, max = 200, message = "La dirección debe tener entre 1 y 200 caracteres")
    private String direccion;

    @Pattern(regexp = "^[0-9+\\-()\\s]{7,20}$", message = "El formato del teléfono es inválido")
    private String telefono;

    @Size(min = 4, max = 64, message = "La contraseña debe tener entre 4 y 64 caracteres")
    private String contrasena;

    private Boolean estado;
}