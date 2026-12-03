package com.banco.cuentas.controller;

import com.banco.cuentas.dto.CuentaPatchDTO;
import com.banco.cuentas.dto.CuentaRequestDTO;
import com.banco.cuentas.dto.CuentaResponseDTO;
import com.banco.cuentas.dto.CuentaUpdateDTO;
import com.banco.cuentas.service.CuentaService;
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
@RequestMapping("/api/cuentas")
@RequiredArgsConstructor
@Tag(name = "Cuentas", description = "Operaciones CRUD de cuentas bancarias")
public class CuentaController {

    private final CuentaService cuentaService;

    @GetMapping
    @Operation(summary = "Listar todas las cuentas")
    public ResponseEntity<List<CuentaResponseDTO>> listarCuentas() {
        return ResponseEntity.ok(cuentaService.listarTodas());
    }

    @GetMapping("/{identificador}")
    @Operation(summary = "Obtener cuenta por número de cuenta o ID")
    public ResponseEntity<CuentaResponseDTO> obtenerCuenta(@PathVariable String identificador) {
        return ResponseEntity.ok(cuentaService.obtenerPorIdentificador(identificador));
    }

    @PostMapping
    @Operation(summary = "Crear una nueva cuenta bancaria")
    public ResponseEntity<CuentaResponseDTO> crearCuenta(@Valid @RequestBody CuentaRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cuentaService.crear(request));
    }

    @PutMapping("/{identificador}")
    @Operation(summary = "Actualizar completamente una cuenta")
    public ResponseEntity<CuentaResponseDTO> actualizarCuenta(
            @PathVariable String identificador,
            @Valid @RequestBody CuentaUpdateDTO request) {
        return ResponseEntity.ok(cuentaService.actualizar(identificador, request));
    }

    @PatchMapping("/{identificador}")
    @Operation(summary = "Actualizar parcialmente una cuenta")
    public ResponseEntity<CuentaResponseDTO> actualizarParcialCuenta(
            @PathVariable String identificador,
            @Valid @RequestBody CuentaPatchDTO request) {
        return ResponseEntity.ok(cuentaService.actualizarParcial(identificador, request));
    }

    @DeleteMapping("/{identificador}")
    @Operation(summary = "Eliminar una cuenta sin movimientos")
    public ResponseEntity<Void> eliminarCuenta(@PathVariable String identificador) {
        cuentaService.eliminar(identificador);
        return ResponseEntity.noContent().build();
    }
}