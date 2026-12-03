package com.banco.cuentas.controller;

import com.banco.cuentas.dto.MovimientoPatchDTO;
import com.banco.cuentas.dto.MovimientoRequestDTO;
import com.banco.cuentas.dto.MovimientoResponseDTO;
import com.banco.cuentas.dto.MovimientoUpdateDTO;
import com.banco.cuentas.service.MovimientoService;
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
@RequestMapping("/api/movimientos")
@RequiredArgsConstructor
@Tag(name = "Movimientos", description = "Registro y gestión de depósitos y retiros")
public class MovimientoController {

    private final MovimientoService movimientoService;

    @GetMapping
    @Operation(summary = "Listar todos los movimientos")
    public ResponseEntity<List<MovimientoResponseDTO>> listarMovimientos() {
        return ResponseEntity.ok(movimientoService.listarTodos());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un movimiento por ID")
    public ResponseEntity<MovimientoResponseDTO> obtenerMovimiento(@PathVariable Long id) {
        return ResponseEntity.ok(movimientoService.obtenerPorId(id));
    }

    @PostMapping
    @Operation(summary = "Registrar un nuevo movimiento (depósito o retiro)")
    public ResponseEntity<MovimientoResponseDTO> registrarMovimiento(@Valid @RequestBody MovimientoRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(movimientoService.registrar(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un movimiento y recalcular saldo")
    public ResponseEntity<MovimientoResponseDTO> actualizarMovimiento(
            @PathVariable Long id,
            @Valid @RequestBody MovimientoUpdateDTO request) {
        return ResponseEntity.ok(movimientoService.actualizar(id, request));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Actualizar parcialmente un movimiento y recalcular saldo")
    public ResponseEntity<MovimientoResponseDTO> actualizarParcialMovimiento(
            @PathVariable Long id,
            @Valid @RequestBody MovimientoPatchDTO request) {
        return ResponseEntity.ok(movimientoService.actualizarParcial(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un movimiento y revertir su impacto en el saldo")
    public ResponseEntity<Void> eliminarMovimiento(@PathVariable Long id) {
        movimientoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}