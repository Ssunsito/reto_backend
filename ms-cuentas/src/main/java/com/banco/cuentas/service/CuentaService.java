package com.banco.cuentas.service;

import com.banco.cuentas.dto.CuentaPatchDTO;
import com.banco.cuentas.dto.CuentaRequestDTO;
import com.banco.cuentas.dto.CuentaResponseDTO;
import com.banco.cuentas.dto.CuentaUpdateDTO;

import java.util.List;

public interface CuentaService {

    List<CuentaResponseDTO> listarTodas();

    CuentaResponseDTO obtenerPorIdentificador(String identificador);

    CuentaResponseDTO crear(CuentaRequestDTO request);

    CuentaResponseDTO actualizar(String identificador, CuentaUpdateDTO request);

    CuentaResponseDTO actualizarParcial(String identificador, CuentaPatchDTO request);

    void eliminar(String identificador);
}