package com.banco.cuentas.controller;

import com.banco.cuentas.dto.MovimientoRequestDTO;
import com.banco.cuentas.dto.MovimientoResponseDTO;
import com.banco.cuentas.exception.SaldoNoDisponibleException;
import com.banco.cuentas.service.MovimientoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MovimientoController.class)
class MovimientoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MovimientoService movimientoService;

    @Test
    @DisplayName("Endpoint POST /api/movimientos retorna 201 en depósito válido")
    void debeRegistrarMovimientoRetornando201() throws Exception {
        MovimientoRequestDTO request = MovimientoRequestDTO.builder()
                .numeroCuenta("225487")
                .tipoMovimiento("Deposito")
                .valor(new BigDecimal("600.00"))
                .build();

        MovimientoResponseDTO response = MovimientoResponseDTO.builder()
                .id(2L)
                .fecha(OffsetDateTime.now())
                .tipoMovimiento("Deposito")
                .valor(new BigDecimal("600.00"))
                .saldo(new BigDecimal("700.00"))
                .numeroCuenta("225487")
                .tipoCuenta("Corriente")
                .clienteNombre("Marianela Montalvo")
                .build();

        when(movimientoService.registrar(any(MovimientoRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/api/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldo").value(700.00))
                .andExpect(jsonPath("$.tipoMovimiento").value("Deposito"));
    }

    @Test
    @DisplayName("Endpoint POST /api/movimientos retorna 422 con 'Saldo no disponible'")
    void debeRetornar422CuandoSaldoNoDisponible() throws Exception {
        MovimientoRequestDTO request = MovimientoRequestDTO.builder()
                .numeroCuenta("496825")
                .tipoMovimiento("Retiro")
                .valor(new BigDecimal("500.00"))
                .build();

        when(movimientoService.registrar(any(MovimientoRequestDTO.class)))
                .thenThrow(new SaldoNoDisponibleException("Saldo no disponible"));

        mockMvc.perform(post("/api/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Saldo no disponible"))
                .andExpect(jsonPath("$.message").value("Saldo no disponible"));
    }
}