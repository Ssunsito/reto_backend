package com.banco.clientes.integration;

import com.banco.clientes.domain.model.Cliente;
import com.banco.clientes.dto.ClientePatchDTO;
import com.banco.clientes.dto.ClienteRequestDTO;
import com.banco.clientes.dto.ClienteResponseDTO;
import com.banco.clientes.repository.ClienteRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class ClienteIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbitmq = new RabbitMQContainer("rabbitmq:3.13-management-alpine")
            .withStartupTimeout(Duration.ofMinutes(2));

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ClienteRepository clienteRepository;

    @Test
    @DisplayName("F6: Ciclo CRUD completo de Cliente contra PostgreSQL y RabbitMQ reales")
    void debeEjecutarCicloCrudCompletoDeCliente() {
        ClienteRequestDTO nuevo = ClienteRequestDTO.builder()
                .clienteId("CLI-INT-99")
                .nombre("María Elena Suárez")
                .genero("Femenino")
                .edad(34)
                .identificacion("1710099900")
                .direccion("Av. República N34-10")
                .telefono("0987654321")
                .contrasena("ClaveSegura99")
                .estado(true)
                .build();

        ResponseEntity<ClienteResponseDTO> createRes = restTemplate.postForEntity(
                "/api/clientes", nuevo, ClienteResponseDTO.class);

        assertThat(createRes.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(createRes.getBody()).isNotNull();
        assertThat(createRes.getBody().getClienteId()).isEqualTo("CLI-INT-99");

        // Verificar en BD que la contraseña se almacenó encriptada con BCrypt (nunca en texto plano)
        Cliente enBd = clienteRepository.findByClienteId("CLI-INT-99").orElseThrow();
        assertThat(enBd.getContrasena()).startsWith("$2a$");
        assertThat(enBd.getContrasena()).isNotEqualTo("ClaveSegura99");

        // PATCH parcial
        ClientePatchDTO patch = ClientePatchDTO.builder().direccion("Av. Colón E4-12").build();
        ResponseEntity<ClienteResponseDTO> patchRes = restTemplate.exchange(
                "/api/clientes/CLI-INT-99", HttpMethod.PATCH, new HttpEntity<>(patch), ClienteResponseDTO.class);
        assertThat(patchRes.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(patchRes.getBody()).isNotNull();
        assertThat(patchRes.getBody().getDireccion()).isEqualTo("Av. Colón E4-12");

        // DELETE
        ResponseEntity<Void> deleteRes = restTemplate.exchange(
                "/api/clientes/CLI-INT-99", HttpMethod.DELETE, null, Void.class);
        assertThat(deleteRes.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(clienteRepository.findByClienteId("CLI-INT-99")).isEmpty();
    }
}