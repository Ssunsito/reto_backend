package com.banco.cuentas.service;

import com.banco.cuentas.domain.model.Cuenta;
import com.banco.cuentas.domain.model.Movimiento;
import com.banco.cuentas.dto.MovimientoPatchDTO;
import com.banco.cuentas.dto.MovimientoRequestDTO;
import com.banco.cuentas.dto.MovimientoResponseDTO;
import com.banco.cuentas.dto.MovimientoUpdateDTO;
import com.banco.cuentas.exception.BusinessException;
import com.banco.cuentas.exception.ResourceNotFoundException;
import com.banco.cuentas.exception.SaldoNoDisponibleException;
import com.banco.cuentas.mapper.MovimientoMapper;
import com.banco.cuentas.repository.CuentaRepository;
import com.banco.cuentas.repository.MovimientoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MovimientoServiceImpl implements MovimientoService {

    private static final String MSG_SALDO_NO_DISPONIBLE = "Saldo no disponible";

    private final MovimientoRepository movimientoRepository;
    private final CuentaRepository cuentaRepository;
    private final MovimientoMapper movimientoMapper;

    @Override
    @Transactional(readOnly = true)
    public List<MovimientoResponseDTO> listarTodos() {
        return movimientoRepository.findAllByOrderByFechaDescIdDesc().stream()
                .map(movimientoMapper::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MovimientoResponseDTO obtenerPorId(Long id) {
        Movimiento movimiento = movimientoRepository.findWithCuentaById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movimiento no encontrado con id: " + id));
        return movimientoMapper.toResponseDto(movimiento);
    }

    @Override
    @Transactional
    public MovimientoResponseDTO registrar(MovimientoRequestDTO request) {
        Cuenta cuenta = cuentaRepository.findByNumeroCuentaForUpdate(request.getNumeroCuenta().trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cuenta no encontrada: " + request.getNumeroCuenta()
                ));

        validarCuentaYClienteActivos(cuenta);

        NormalizedMovement normalized = normalizarMovimiento(request.getTipoMovimiento(), request.getValor());
        BigDecimal nuevoSaldo = cuenta.getSaldoDisponible().add(normalized.valorFirmado());

        if (nuevoSaldo.compareTo(BigDecimal.ZERO) < 0) {
            throw new SaldoNoDisponibleException(MSG_SALDO_NO_DISPONIBLE);
        }

        cuenta.setSaldoDisponible(nuevoSaldo);
        cuentaRepository.save(cuenta);

        Movimiento movimiento = Movimiento.builder()
                .fecha(request.getFecha() != null ? request.getFecha() : OffsetDateTime.now())
                .tipoMovimiento(normalized.tipo())
                .valor(normalized.valorFirmado())
                .saldo(nuevoSaldo)
                .cuenta(cuenta)
                .build();

        Movimiento guardado = movimientoRepository.save(movimiento);
        log.info("Movimiento registrado: id={}, cuenta={}, tipo={}, valor={}, saldo={}",
                guardado.getId(), cuenta.getNumeroCuenta(), guardado.getTipoMovimiento(),
                guardado.getValor(), guardado.getSaldo());

        return movimientoMapper.toResponseDto(guardado);
    }

    @Override
    @Transactional
    public MovimientoResponseDTO actualizar(Long id, MovimientoUpdateDTO request) {
        Movimiento movimiento = movimientoRepository.findWithCuentaById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movimiento no encontrado con id: " + id));

        Cuenta cuenta = cuentaRepository.findByIdForUpdate(movimiento.getCuenta().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta asociada no encontrada"));

        NormalizedMovement normalized = normalizarMovimiento(request.getTipoMovimiento(), request.getValor());
        BigDecimal delta = normalized.valorFirmado().subtract(movimiento.getValor());
        BigDecimal nuevoSaldoCuenta = cuenta.getSaldoDisponible().add(delta);

        if (nuevoSaldoCuenta.compareTo(BigDecimal.ZERO) < 0) {
            throw new SaldoNoDisponibleException(MSG_SALDO_NO_DISPONIBLE);
        }

        cuenta.setSaldoDisponible(nuevoSaldoCuenta);
        cuentaRepository.save(cuenta);

        movimiento.setTipoMovimiento(normalized.tipo());
        movimiento.setValor(normalized.valorFirmado());
        movimiento.setSaldo(movimiento.getSaldo().add(delta));
        if (request.getFecha() != null) {
            movimiento.setFecha(request.getFecha());
        }

        Movimiento actualizado = movimientoRepository.save(movimiento);
        log.info("Movimiento actualizado (PUT): id={}, nuevoSaldoCuenta={}", id, nuevoSaldoCuenta);
        return movimientoMapper.toResponseDto(actualizado);
    }

    @Override
    @Transactional
    public MovimientoResponseDTO actualizarParcial(Long id, MovimientoPatchDTO request) {
        Movimiento movimiento = movimientoRepository.findWithCuentaById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movimiento no encontrado con id: " + id));

        Cuenta cuenta = cuentaRepository.findByIdForUpdate(movimiento.getCuenta().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta asociada no encontrada"));

        String tipoObjetivo = request.getTipoMovimiento() != null
                ? request.getTipoMovimiento()
                : movimiento.getTipoMovimiento();
        BigDecimal valorObjetivo = request.getValor() != null
                ? request.getValor()
                : movimiento.getValor();

        NormalizedMovement normalized = normalizarMovimiento(tipoObjetivo, valorObjetivo);
        BigDecimal delta = normalized.valorFirmado().subtract(movimiento.getValor());
        BigDecimal nuevoSaldoCuenta = cuenta.getSaldoDisponible().add(delta);

        if (nuevoSaldoCuenta.compareTo(BigDecimal.ZERO) < 0) {
            throw new SaldoNoDisponibleException(MSG_SALDO_NO_DISPONIBLE);
        }

        cuenta.setSaldoDisponible(nuevoSaldoCuenta);
        cuentaRepository.save(cuenta);

        movimiento.setTipoMovimiento(normalized.tipo());
        movimiento.setValor(normalized.valorFirmado());
        movimiento.setSaldo(movimiento.getSaldo().add(delta));
        if (request.getFecha() != null) {
            movimiento.setFecha(request.getFecha());
        }

        Movimiento actualizado = movimientoRepository.save(movimiento);
        log.info("Movimiento actualizado parcialmente (PATCH): id={}", id);
        return movimientoMapper.toResponseDto(actualizado);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Movimiento movimiento = movimientoRepository.findWithCuentaById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movimiento no encontrado con id: " + id));

        Cuenta cuenta = cuentaRepository.findByIdForUpdate(movimiento.getCuenta().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta asociada no encontrada"));

        BigDecimal saldoRevertido = cuenta.getSaldoDisponible().subtract(movimiento.getValor());
        if (saldoRevertido.compareTo(BigDecimal.ZERO) < 0) {
            throw new SaldoNoDisponibleException(MSG_SALDO_NO_DISPONIBLE);
        }

        cuenta.setSaldoDisponible(saldoRevertido);
        cuentaRepository.save(cuenta);
        movimientoRepository.delete(movimiento);
        log.info("Movimiento eliminado y saldo revertido: id={}, cuenta={}, saldoActual={}",
                id, cuenta.getNumeroCuenta(), saldoRevertido);
    }

    private void validarCuentaYClienteActivos(Cuenta cuenta) {
        if (!cuenta.estaActiva()) {
            throw new BusinessException("La cuenta " + cuenta.getNumeroCuenta() + " se encuentra inactiva");
        }
        if (!cuenta.getCliente().estaActivo()) {
            throw new BusinessException("El cliente asociado a la cuenta se encuentra inactivo");
        }
    }

    private NormalizedMovement normalizarMovimiento(String tipoInput, BigDecimal valorInput) {
        if (valorInput == null || valorInput.compareTo(BigDecimal.ZERO) == 0) {
            throw new BusinessException("El valor del movimiento no puede ser cero");
        }

        if (tipoInput == null || tipoInput.isBlank()) {
            String tipoInferido = valorInput.compareTo(BigDecimal.ZERO) > 0 ? "Deposito" : "Retiro";
            return new NormalizedMovement(tipoInferido, valorInput);
        }

        if ("Retiro".equals(tipoInput)) {
            BigDecimal valorNegativo = valorInput.compareTo(BigDecimal.ZERO) > 0
                    ? valorInput.negate()
                    : valorInput;
            return new NormalizedMovement("Retiro", valorNegativo);
        }

        if ("Deposito".equals(tipoInput)) {
            if (valorInput.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("Un movimiento de tipo Deposito no puede tener un valor negativo");
            }
            return new NormalizedMovement("Deposito", valorInput);
        }

        throw new BusinessException("Tipo de movimiento inválido: " + tipoInput);
    }

    private record NormalizedMovement(String tipo, BigDecimal valorFirmado) {
    }
}