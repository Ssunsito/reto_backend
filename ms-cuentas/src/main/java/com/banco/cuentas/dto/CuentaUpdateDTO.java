package com.banco.cuentas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CuentaUpdateDTO {

    @NotBlank(message = "El tipo de cuenta es obligatorio")
    @Pattern(regexp = "^(Ahorro|Ahorros|Corriente)$", message = "Tipo de cuenta debe ser Ahorro, Ahorros o Corriente")
    private String tipoCuenta;

    @NotNull(message = "El estado es obligatorio")
    private Boolean estado;
}