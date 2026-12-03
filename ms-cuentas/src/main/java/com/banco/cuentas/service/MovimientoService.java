package com.banco.cuentas.service;

import com.banco.cuentas.dto.MovimientoPatchDTO;
import com.banco.cuentas.dto.MovimientoRequestDTO;
import com.banco.cuentas.dto.MovimientoResponseDTO;
import com.banco.cuentas.dto.MovimientoUpdateDTO;

import java.util.List;

public interface MovimientoService {

    List<MovimientoResponseDTO> listarTodos();

    MovimientoResponseDTO obtenerPorId(Long id);

    MovimientoResponseDTO registrar(MovimientoRequestDTO request);

    MovimientoResponseDTO actualizar(Long id, MovimientoUpdateDTO request);

    MovimientoResponseDTO actualizarParcial(Long id, MovimientoPatchDTO request);

    void eliminar(Long id);
}