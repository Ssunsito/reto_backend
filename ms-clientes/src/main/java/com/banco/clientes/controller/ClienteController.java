package com.banco.clientes.controller;

import com.banco.clientes.dto.ClientePatchDTO;
import com.banco.clientes.dto.ClienteRequestDTO;
import com.banco.clientes.dto.ClienteResponseDTO;
import com.banco.clientes.dto.ClienteUpdateDTO;
import com.banco.clientes.service.ClienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
@Tag(name = "Clientes", description = "Operaciones CRUD de clientes")
public class ClienteController {

    private final ClienteService clienteService;

    @GetMapping
    @Operation(summary = "Listar todos los clientes")
    public ResponseEntity<List<ClienteResponseDTO>> listarClientes() {
        return ResponseEntity.ok(clienteService.listarTodos());
    }

    @GetMapping("/{identificador}")
    @Operation(summary = "Obtener cliente por clienteId (ej. CLI-001) o id numérico")
    public ResponseEntity<ClienteResponseDTO> obtenerCliente(@PathVariable String identificador) {
        return ResponseEntity.ok(clienteService.obtenerPorIdentificador(identificador));
    }

    @PostMapping
    @Operation(summary = "Crear un nuevo cliente")
    public ResponseEntity<ClienteResponseDTO> crearCliente(@Valid @RequestBody ClienteRequestDTO request) {
        ClienteResponseDTO creado = clienteService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PutMapping("/{identificador}")
    @Operation(summary = "Actualizar completamente un cliente existente")
    public ResponseEntity<ClienteResponseDTO> actualizarCliente(
            @PathVariable String identificador,
            @Valid @RequestBody ClienteUpdateDTO request) {
        return ResponseEntity.ok(clienteService.actualizar(identificador, request));
    }

    @PatchMapping("/{identificador}")
    @Operation(summary = "Actualizar parcialmente un cliente existente")
    public ResponseEntity<ClienteResponseDTO> actualizarParcialCliente(
            @PathVariable String identificador,
            @Valid @RequestBody ClientePatchDTO request) {
        return ResponseEntity.ok(clienteService.actualizarParcial(identificador, request));
    }

    @DeleteMapping("/{identificador}")
    @Operation(summary = "Eliminar un cliente")
    public ResponseEntity<Void> eliminarCliente(@PathVariable String identificador) {
        clienteService.eliminar(identificador);
        return ResponseEntity.noContent().build();
    }
}