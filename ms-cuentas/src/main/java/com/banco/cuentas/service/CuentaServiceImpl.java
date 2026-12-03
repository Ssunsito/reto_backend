package com.banco.cuentas.service;

import com.banco.cuentas.domain.model.ClienteReplica;
import com.banco.cuentas.domain.model.Cuenta;
import com.banco.cuentas.dto.CuentaPatchDTO;
import com.banco.cuentas.dto.CuentaRequestDTO;
import com.banco.cuentas.dto.CuentaResponseDTO;
import com.banco.cuentas.dto.CuentaUpdateDTO;
import com.banco.cuentas.exception.BusinessException;
import com.banco.cuentas.exception.DuplicateResourceException;
import com.banco.cuentas.exception.ResourceNotFoundException;
import com.banco.cuentas.mapper.CuentaMapper;
import com.banco.cuentas.repository.ClienteReplicaRepository;
import com.banco.cuentas.repository.CuentaRepository;
import com.banco.cuentas.repository.MovimientoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CuentaServiceImpl implements CuentaService {

    private final CuentaRepository cuentaRepository;
    private final ClienteReplicaRepository clienteReplicaRepository;
    private final MovimientoRepository movimientoRepository;
    private final CuentaMapper cuentaMapper;

    @Override
    @Transactional(readOnly = true)
    public List<CuentaResponseDTO> listarTodas() {
        return cuentaRepository.findAll().stream()
                .map(cuentaMapper::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CuentaResponseDTO obtenerPorIdentificador(String identificador) {
        return cuentaMapper.toResponseDto(buscarCuenta(identificador));
    }

    @Override
    @Transactional
    public CuentaResponseDTO crear(CuentaRequestDTO request) {
        if (cuentaRepository.existsByNumeroCuenta(request.getNumeroCuenta().trim())) {
            throw new DuplicateResourceException(
                    "Ya existe una cuenta registrada con el número: " + request.getNumeroCuenta()
            );
        }

        ClienteReplica cliente = resolverCliente(request.getClienteId());
        if (!cliente.estaActivo()) {
            throw new BusinessException("No se puede crear una cuenta para un cliente inactivo: " + cliente.getNombre());
        }

        Cuenta cuenta = cuentaMapper.toEntity(request);
        cuenta.setNumeroCuenta(request.getNumeroCuenta().trim());
        cuenta.setCliente(cliente);

        Cuenta guardada = cuentaRepository.save(cuenta);
        log.info("Cuenta creada: numeroCuenta={}, clienteId={}", guardada.getNumeroCuenta(), cliente.getClienteId());
        return cuentaMapper.toResponseDto(guardada);
    }

    @Override
    @Transactional
    public CuentaResponseDTO actualizar(String identificador, CuentaUpdateDTO request) {
        Cuenta cuenta = buscarCuenta(identificador);
        cuentaMapper.updateEntity(request, cuenta);
        Cuenta actualizada = cuentaRepository.save(cuenta);
        log.info("Cuenta actualizada (PUT): numeroCuenta={}", actualizada.getNumeroCuenta());
        return cuentaMapper.toResponseDto(actualizada);
    }

    @Override
    @Transactional
    public CuentaResponseDTO actualizarParcial(String identificador, CuentaPatchDTO request) {
        Cuenta cuenta = buscarCuenta(identificador);
        cuentaMapper.patchEntity(request, cuenta);
        Cuenta actualizada = cuentaRepository.save(cuenta);
        log.info("Cuenta actualizada parcialmente (PATCH): numeroCuenta={}", actualizada.getNumeroCuenta());
        return cuentaMapper.toResponseDto(actualizada);
    }

    @Override
    @Transactional
    public void eliminar(String identificador) {
        Cuenta cuenta = buscarCuenta(identificador);
        if (movimientoRepository.existsByCuentaId(cuenta.getId())) {
            throw new BusinessException(
                    "No se puede eliminar la cuenta " + cuenta.getNumeroCuenta() + " porque posee movimientos registrados"
            );
        }
        cuentaRepository.delete(cuenta);
        log.info("Cuenta eliminada: numeroCuenta={}", cuenta.getNumeroCuenta());
    }

    private Cuenta buscarCuenta(String identificador) {
        return cuentaRepository.findByNumeroCuenta(identificador)
                .or(() -> {
                    if (identificador.chars().allMatch(Character::isDigit)) {
                        return cuentaRepository.findWithClienteById(Long.parseLong(identificador));
                    }
                    return java.util.Optional.empty();
                })
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cuenta no encontrada con identificador: " + identificador
                ));
    }

    private ClienteReplica resolverCliente(String refCliente) {
        String key = refCliente.trim();
        return clienteReplicaRepository.findById(key)
                .or(() -> clienteReplicaRepository.findByIdentificacion(key))
                .or(() -> clienteReplicaRepository.findFirstByNombreIgnoreCase(key))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cliente no encontrado en proyección local con identificador: " + refCliente
                ));
    }
}