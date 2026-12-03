package com.banco.cuentas.controller;

import com.banco.cuentas.dto.ReporteEstadoCuentaDTO;
import com.banco.cuentas.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
@Tag(name = "Reportes", description = "Generación de estados de cuenta por cliente y fechas")
public class ReporteController {

    private final ReporteService reporteService;

    @GetMapping
    @Operation(summary = "Generar reporte de estado de cuenta por rango de fechas y cliente")
    public ResponseEntity<List<ReporteEstadoCuentaDTO>> generarEstadoCuenta(
            @Parameter(description = "Rango de fechas: YYYY-MM-DD,YYYY-MM-DD o dd/MM/yyyy,dd/MM/yyyy", example = "2026-01-01,2026-12-31")
            @RequestParam("fecha") String fecha,
            @Parameter(description = "clienteId (ej. CLI-002)")
            @RequestParam(value = "clienteId", required = false) String clienteId,
            @Parameter(description = "Alternativa por nombre o identificación del cliente")
            @RequestParam(value = "cliente", required = false) String cliente) {

        String clienteRef = (clienteId != null && !clienteId.isBlank()) ? clienteId : cliente;
        return ResponseEntity.ok(reporteService.generarEstadoCuenta(fecha, clienteRef));
    }
}