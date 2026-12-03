package com.banco.clientes.service;

import com.banco.clientes.dto.ClientePatchDTO;
import com.banco.clientes.dto.ClienteRequestDTO;
import com.banco.clientes.dto.ClienteResponseDTO;
import com.banco.clientes.dto.ClienteUpdateDTO;

import java.util.List;

public interface ClienteService {

    List<ClienteResponseDTO> listarTodos();

    ClienteResponseDTO obtenerPorIdentificador(String identificador);

    ClienteResponseDTO crear(ClienteRequestDTO request);

    ClienteResponseDTO actualizar(String identificador, ClienteUpdateDTO request);

    ClienteResponseDTO actualizarParcial(String identificador, ClientePatchDTO request);

    void eliminar(String identificador);
}