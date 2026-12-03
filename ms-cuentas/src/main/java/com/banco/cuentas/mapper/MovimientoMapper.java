package com.banco.cuentas.mapper;

import com.banco.cuentas.domain.model.Movimiento;
import com.banco.cuentas.dto.MovimientoResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MovimientoMapper {

    @Mapping(target = "numeroCuenta", source = "cuenta.numeroCuenta")
    @Mapping(target = "tipoCuenta", source = "cuenta.tipoCuenta")
    @Mapping(target = "clienteNombre", source = "cuenta.cliente.nombre")
    MovimientoResponseDTO toResponseDto(Movimiento entity);
}