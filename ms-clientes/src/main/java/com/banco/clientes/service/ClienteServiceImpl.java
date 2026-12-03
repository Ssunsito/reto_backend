package com.banco.clientes.service;

import com.banco.clientes.domain.model.Cliente;
import com.banco.clientes.dto.ClientePatchDTO;
import com.banco.clientes.dto.ClienteRequestDTO;
import com.banco.clientes.dto.ClienteResponseDTO;
import com.banco.clientes.dto.ClienteUpdateDTO;
import com.banco.clientes.event.ClienteEventoDTO;
import com.banco.clientes.exception.DuplicateResourceException;
import com.banco.clientes.exception.ResourceNotFoundException;
import com.banco.clientes.mapper.ClienteMapper;
import com.banco.clientes.repository.ClienteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepository clienteRepository;
    private final ClienteMapper clienteMapper;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public List<ClienteResponseDTO> listarTodos() {
        return clienteRepository.findAll().stream()
                .map(clienteMapper::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponseDTO obtenerPorIdentificador(String identificador) {
        Cliente cliente = buscarCliente(identificador);
        return clienteMapper.toResponseDto(cliente);
    }

    @Override
    @Transactional
    public ClienteResponseDTO crear(ClienteRequestDTO request) {
        if (clienteRepository.existsByIdentificacion(request.getIdentificacion())) {
            throw new DuplicateResourceException(
                    "Ya existe un cliente registrado con la identificación: " + request.getIdentificacion()
            );
        }

        String clienteId = (request.getClienteId() != null && !request.getClienteId().isBlank())
                ? request.getClienteId().trim()
                : generarClienteId();

        if (clienteRepository.existsByClienteId(clienteId)) {
            throw new DuplicateResourceException(
                    "Ya existe un cliente registrado con el clienteId: " + clienteId
            );
        }

        Cliente cliente = clienteMapper.toEntity(request);
        cliente.setClienteId(clienteId);
        cliente.setContrasena(passwordEncoder.encode(request.getContrasena()));

        Cliente guardado = clienteRepository.save(cliente);
        log.info("Cliente creado exitosamente: clienteId={}, id={}", guardado.getClienteId(), guardado.getId());

        publicarEvento("CLIENTE_CREADO", guardado);
        return clienteMapper.toResponseDto(guardado);
    }

    @Override
    @Transactional
    public ClienteResponseDTO actualizar(String identificador, ClienteUpdateDTO request) {
        Cliente cliente = buscarCliente(identificador);

        if (clienteRepository.existsByIdentificacionAndIdNot(request.getIdentificacion(), cliente.getId())) {
            throw new DuplicateResourceException(
                    "La identificación " + request.getIdentificacion() + " ya pertenece a otro cliente"
            );
        }

        clienteMapper.updateEntity(request, cliente);
        if (request.getContrasena() != null && !request.getContrasena().isBlank()) {
            cliente.setContrasena(passwordEncoder.encode(request.getContrasena()));
        }

        Cliente actualizado = clienteRepository.save(cliente);
        log.info("Cliente actualizado (PUT): clienteId={}", actualizado.getClienteId());

        publicarEvento("CLIENTE_ACTUALIZADO", actualizado);
        return clienteMapper.toResponseDto(actualizado);
    }

    @Override
    @Transactional
    public ClienteResponseDTO actualizarParcial(String identificador, ClientePatchDTO request) {
        Cliente cliente = buscarCliente(identificador);

        if (request.getIdentificacion() != null
                && clienteRepository.existsByIdentificacionAndIdNot(request.getIdentificacion(), cliente.getId())) {
            throw new DuplicateResourceException(
                    "La identificación " + request.getIdentificacion() + " ya pertenece a otro cliente"
            );
        }

        clienteMapper.patchEntity(request, cliente);
        if (request.getContrasena() != null && !request.getContrasena().isBlank()) {
            cliente.setContrasena(passwordEncoder.encode(request.getContrasena()));
        }

        Cliente actualizado = clienteRepository.save(cliente);
        log.info("Cliente actualizado parcialmente (PATCH): clienteId={}", actualizado.getClienteId());

        publicarEvento("CLIENTE_ACTUALIZADO", actualizado);
        return clienteMapper.toResponseDto(actualizado);
    }

    @Override
    @Transactional
    public void eliminar(String identificador) {
        Cliente cliente = buscarCliente(identificador);
        clienteRepository.delete(cliente);
        log.info("Cliente eliminado: clienteId={}", cliente.getClienteId());

        publicarEvento("CLIENTE_ELIMINADO", cliente);
    }

    private Cliente buscarCliente(String identificador) {
        return clienteRepository.findByClienteId(identificador)
                .or(() -> {
                    if (identificador.chars().allMatch(Character::isDigit)) {
                        return clienteRepository.findById(Long.parseLong(identificador));
                    }
                    return java.util.Optional.empty();
                })
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cliente no encontrado con identificador: " + identificador
                ));
    }

    private String generarClienteId() {
        return "CLI-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private void publicarEvento(String eventType, Cliente cliente) {
        ClienteEventoDTO evento = ClienteEventoDTO.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(eventType)
                .clienteId(cliente.getClienteId())
                .nombre(cliente.getNombre())
                .identificacion(cliente.getIdentificacion())
                .estado(cliente.getEstado())
                .occurredAt(OffsetDateTime.now())
                .build();
        eventPublisher.publishEvent(evento);
    }
}