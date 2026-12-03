package com.banco.cuentas.dto;

import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MovimientoPatchDTO {

    @Pattern(regexp = "^(Deposito|Retiro)$", message = "El tipo de movimiento debe ser Deposito o Retiro")
    private String tipoMovimiento;

    private BigDecimal valor;

    private OffsetDateTime fecha;
}