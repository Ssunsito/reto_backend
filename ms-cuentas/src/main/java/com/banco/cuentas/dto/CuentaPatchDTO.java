package com.banco.cuentas.dto;

import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CuentaPatchDTO {

    @Pattern(regexp = "^(Ahorro|Ahorros|Corriente)$", message = "Tipo de cuenta debe ser Ahorro, Ahorros o Corriente")
    private String tipoCuenta;

    private Boolean estado;
}