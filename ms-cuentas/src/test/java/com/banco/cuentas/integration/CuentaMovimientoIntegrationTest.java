package com.banco.cuentas.integration;

import com.banco.cuentas.dto.CuentaRequestDTO;
import com.banco.cuentas.dto.CuentaResponseDTO;
import com.banco.cuentas.dto.MovimientoRequestDTO;
import com.banco.cuentas.dto.MovimientoResponseDTO;
import com.banco.cuentas.dto.ReporteEstadoCuentaDTO;
import com.banco.cuentas.event.ClienteEventoDTO;
import com.banco.cuentas.repository.ClienteReplicaRepository;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class CuentaMovimientoIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbitmq = new RabbitMQContainer("rabbitmq:3.13-management-alpine")
            .withStartupTimeout(Duration.ofMinutes(2));

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private ClienteReplicaRepository clienteReplicaRepository;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    @DisplayName("F6: Flujo integral RabbitMQ -> Cuenta -> Movimientos -> Saldo no disponible -> Reporte JSON")
    void debeSincronizarClienteAsincronamenteYProcesarMovimientosYReporte() {
        // 1. Publicar evento asíncrono simulando a ms-clientes
        ClienteEventoDTO evento = ClienteEventoDTO.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("CLIENTE_CREADO")
                .clienteId("CLI-INT-01")
                .nombre("Sofía Paredes")
                .identificacion("1710044455")
                .estado(true)
                .occurredAt(OffsetDateTime.now())
                .build();

        rabbitTemplate.convertAndSend("banco.clientes.exchange", "cliente.creado", evento);

        // 2. Esperar confirmación de consumo asíncrono e idempotente en PostgreSQL
        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .until(() -> clienteReplicaRepository.findById("CLI-INT-01").isPresent());

        // 3. Crear cuenta asociada al cliente sincronizado
        CuentaRequestDTO cuentaReq = CuentaRequestDTO.builder()
                .numeroCuenta("880011")
                .tipoCuenta("Ahorros")
                .saldoInicial(new BigDecimal("500.00"))
                .estado(true)
                .clienteId("CLI-INT-01")
                .build();

        ResponseEntity<CuentaResponseDTO> cuentaRes = restTemplate.postForEntity(
                "/api/cuentas", cuentaReq, CuentaResponseDTO.class);
        assertThat(cuentaRes.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // 4. Registrar depósito de 200.00 -> saldo esperado 700.00
        MovimientoRequestDTO deposito = MovimientoRequestDTO.builder()
                .numeroCuenta("880011")
                .tipoMovimiento("Deposito")
                .valor(new BigDecimal("200.00"))
                .build();

        ResponseEntity<MovimientoResponseDTO> depRes = restTemplate.postForEntity(
                "/api/movimientos", deposito, MovimientoResponseDTO.class);
        assertThat(depRes.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(depRes.getBody()).isNotNull();
        assertThat(depRes.getBody().getSaldo()).isEqualByComparingTo("700.00");

        // 5. Intentar retiro superior al saldo (800.00) -> 422 "Saldo no disponible"
        MovimientoRequestDTO sobregiro = MovimientoRequestDTO.builder()
                .numeroCuenta("880011")
                .tipoMovimiento("Retiro")
                .valor(new BigDecimal("800.00"))
                .build();

        ResponseEntity<String> errorRes = restTemplate.postForEntity("/api/movimientos", sobregiro, String.class);
        assertThat(errorRes.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(errorRes.getBody()).contains("Saldo no disponible");

        // 6. Consultar reporte estado de cuenta
        String hoy = LocalDate.now().toString();
        ResponseEntity<ReporteEstadoCuentaDTO[]> reporteRes = restTemplate.getForEntity(
                "/api/reportes?fecha=" + hoy + "," + hoy + "&clienteId=CLI-INT-01",
                ReporteEstadoCuentaDTO[].class);

        assertThat(reporteRes.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reporteRes.getBody()).isNotNull().hasSize(1);
        assertThat(reporteRes.getBody()[0].getCliente()).isEqualTo("Sofía Paredes");
        assertThat(reporteRes.getBody()[0].getSaldoDisponible()).isEqualByComparingTo("700.00");
    }
}