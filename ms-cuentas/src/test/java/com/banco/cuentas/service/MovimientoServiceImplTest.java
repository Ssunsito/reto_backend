package com.banco.cuentas.service;

import com.banco.cuentas.domain.model.ClienteReplica;
import com.banco.cuentas.domain.model.Cuenta;
import com.banco.cuentas.domain.model.Movimiento;
import com.banco.cuentas.dto.MovimientoRequestDTO;
import com.banco.cuentas.dto.MovimientoResponseDTO;
import com.banco.cuentas.exception.SaldoNoDisponibleException;
import com.banco.cuentas.mapper.MovimientoMapper;
import com.banco.cuentas.repository.CuentaRepository;
import com.banco.cuentas.repository.MovimientoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovimientoServiceImplTest {

    @Mock
    private MovimientoRepository movimientoRepository;

    @Mock
    private CuentaRepository cuentaRepository;

    @Spy
    private MovimientoMapper movimientoMapper = Mappers.getMapper(MovimientoMapper.class);

    @InjectMocks
    private MovimientoServiceImpl movimientoService;

    @Test
    @DisplayName("F2: Debe descontar saldo correctamente al registrar un retiro válido")
    void debeRegistrarRetiroActualizandoSaldoDisponible() {
        Cuenta cuenta = crearCuentaActiva("478758", new BigDecimal("2000.00"));
        when(cuentaRepository.findByNumeroCuentaForUpdate("478758")).thenReturn(Optional.of(cuenta));
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movimientoRepository.save(any(Movimiento.class))).thenAnswer(inv -> {
            Movimiento mov = inv.getArgument(0);
            mov.setId(1L);
            return mov;
        });

        MovimientoRequestDTO request = MovimientoRequestDTO.builder()
                .numeroCuenta("478758")
                .tipoMovimiento("Retiro")
                .valor(new BigDecimal("575.00"))
                .build();

        MovimientoResponseDTO response = movimientoService.registrar(request);

        assertThat(response.getValor()).isEqualByComparingTo("-575.00");
        assertThat(response.getSaldo()).isEqualByComparingTo("1425.00");
        assertThat(cuenta.getSaldoDisponible()).isEqualByComparingTo("1425.00");
    }

    @Test
    @DisplayName("F3: Debe abortar y lanzar exactamente 'Saldo no disponible' cuando el saldo es insuficiente")
    void debeLanzarSaldoNoDisponibleCuandoExcedeSaldo() {
        Cuenta cuenta = crearCuentaActiva("496825", new BigDecimal("100.00"));
        when(cuentaRepository.findByNumeroCuentaForUpdate("496825")).thenReturn(Optional.of(cuenta));

        MovimientoRequestDTO request = MovimientoRequestDTO.builder()
                .numeroCuenta("496825")
                .tipoMovimiento("Retiro")
                .valor(new BigDecimal("540.00"))
                .build();

        assertThatThrownBy(() -> movimientoService.registrar(request))
                .isInstanceOf(SaldoNoDisponibleException.class)
                .hasMessage("Saldo no disponible");

        verify(cuentaRepository, never()).save(any());
        verify(movimientoRepository, never()).save(any());
    }

    private Cuenta crearCuentaActiva(String numero, BigDecimal saldo) {
        ClienteReplica cliente = ClienteReplica.builder()
                .clienteId("CLI-001")
                .nombre("Jose Lema")
                .identificacion("1710010011")
                .estado(true)
                .build();

        return Cuenta.builder()
                .id(1L)
                .numeroCuenta(numero)
                .tipoCuenta("Ahorros")
                .saldoInicial(saldo)
                .saldoDisponible(saldo)
                .estado(true)
                .cliente(cliente)
                .build();
    }
}