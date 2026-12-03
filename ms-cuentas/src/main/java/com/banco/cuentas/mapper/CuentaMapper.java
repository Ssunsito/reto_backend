package com.banco.cuentas.mapper;

import com.banco.cuentas.domain.model.Cuenta;
import com.banco.cuentas.dto.CuentaPatchDTO;
import com.banco.cuentas.dto.CuentaRequestDTO;
import com.banco.cuentas.dto.CuentaResponseDTO;
import com.banco.cuentas.dto.CuentaUpdateDTO;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface CuentaMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "saldoDisponible", source = "saldoInicial")
    @Mapping(target = "cliente", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Cuenta toEntity(CuentaRequestDTO dto);

    @Mapping(target = "clienteId", source = "cliente.clienteId")
    @Mapping(target = "clienteNombre", source = "cliente.nombre")
    CuentaResponseDTO toResponseDto(Cuenta entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "numeroCuenta", ignore = true)
    @Mapping(target = "saldoInicial", ignore = true)
    @Mapping(target = "saldoDisponible", ignore = true)
    @Mapping(target = "cliente", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(CuentaUpdateDTO dto, @MappingTarget Cuenta entity);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "numeroCuenta", ignore = true)
    @Mapping(target = "saldoInicial", ignore = true)
    @Mapping(target = "saldoDisponible", ignore = true)
    @Mapping(target = "cliente", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void patchEntity(CuentaPatchDTO dto, @MappingTarget Cuenta entity);
}