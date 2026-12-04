package com.banco.clientes.service;

import com.banco.clientes.domain.model.Cliente;
import com.banco.clientes.dto.ClienteRequestDTO;
import com.banco.clientes.dto.ClienteResponseDTO;
import com.banco.clientes.event.ClienteEventoDTO;
import com.banco.clientes.exception.DuplicateResourceException;
import com.banco.clientes.mapper.ClienteMapper;
import com.banco.clientes.repository.ClienteRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteServiceImplTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Spy
    private ClienteMapper clienteMapper = Mappers.getMapper(ClienteMapper.class);

    @InjectMocks
    private ClienteServiceImpl clienteService;

    @Test
    @DisplayName("Debe encriptar contraseña, persistir cliente y publicar evento CLIENTE_CREADO")
    void debeCrearClienteEncriptandoContrasenaYPublicandoEvento() {
        ClienteRequestDTO request = ClienteRequestDTO.builder()
                .clienteId("CLI-900")
                .nombre("Ana Torres")
                .genero("Femenino")
                .edad(28)
                .identificacion("1710088899")
                .direccion("Av. Amazonas 100")
                .telefono("0991234567")
                .contrasena("Secreta123")
                .estado(true)
                .build();

        when(clienteRepository.existsByIdentificacion("1710088899")).thenReturn(false);
        when(clienteRepository.existsByClienteId("CLI-900")).thenReturn(false);
        when(passwordEncoder.encode("Secreta123")).thenReturn("$2a$10$hashedPassword");
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(inv -> {
            Cliente saved = inv.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        ClienteResponseDTO response = clienteService.crear(request);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getClienteId()).isEqualTo("CLI-900");
        assertThat(response.getNombre()).isEqualTo("Ana Torres");

        ArgumentCaptor<Cliente> clienteCaptor = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepository).save(clienteCaptor.capture());
        assertThat(clienteCaptor.getValue().getContrasena()).isEqualTo("$2a$10$hashedPassword");

        ArgumentCaptor<ClienteEventoDTO> eventoCaptor = ArgumentCaptor.forClass(ClienteEventoDTO.class);
        verify(eventPublisher).publishEvent(eventoCaptor.capture());
        assertThat(eventoCaptor.getValue().getEventType()).isEqualTo("CLIENTE_CREADO");
        assertThat(eventoCaptor.getValue().getClienteId()).isEqualTo("CLI-900");
    }

    @Test
    @DisplayName("Debe rechazar creación si la identificación ya existe")
    void debeLanzarExcepcionSiIdentificacionExiste() {
        ClienteRequestDTO request = ClienteRequestDTO.builder()
                .nombre("Ana Torres")
                .genero("Femenino")
                .edad(28)
                .identificacion("1710010011")
                .direccion("Av. Amazonas 100")
                .telefono("0991234567")
                .contrasena("1234")
                .estado(true)
                .build();

        when(clienteRepository.existsByIdentificacion("1710010011")).thenReturn(true);

        assertThatThrownBy(() -> clienteService.crear(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("1710010011");

        verify(clienteRepository, never()).save(any());
        verify(eventPublisher, never()).publishEvent(any());
    }
}