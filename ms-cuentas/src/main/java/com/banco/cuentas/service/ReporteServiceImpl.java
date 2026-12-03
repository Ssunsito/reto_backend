package com.banco.cuentas.service;

import com.banco.cuentas.domain.model.ClienteReplica;
import com.banco.cuentas.domain.model.Movimiento;
import com.banco.cuentas.dto.ReporteEstadoCuentaDTO;
import com.banco.cuentas.exception.BusinessException;
import com.banco.cuentas.exception.ResourceNotFoundException;
import com.banco.cuentas.repository.ClienteReplicaRepository;
import com.banco.cuentas.repository.MovimientoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReporteServiceImpl implements ReporteService {

    private static final ZoneId ZONA_LOCAL = ZoneId.of("America/Guayaquil");
    private static final DateTimeFormatter OUTPUT_DATE_FORMAT = DateTimeFormatter.ofPattern("d/M/yyyy");
    private static final List<DateTimeFormatter> INPUT_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy")
    );

    private final ClienteReplicaRepository clienteReplicaRepository;
    private final MovimientoRepository movimientoRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ReporteEstadoCuentaDTO> generarEstadoCuenta(String rangoFechas, String clienteRef) {
        if (clienteRef == null || clienteRef.isBlank()) {
            throw new BusinessException("Debe especificar el parámetro clienteId o cliente para generar el reporte");
        }

        DateRange range = parsearRangoFechas(rangoFechas);
        ClienteReplica cliente = resolverCliente(clienteRef);

        List<Movimiento> movimientos = movimientoRepository.findByClienteAndFechaBetween(
                cliente.getClienteId(),
                range.desde(),
                range.hasta()
        );

        return movimientos.stream()
                .map(m -> ReporteEstadoCuentaDTO.builder()
                        .fecha(m.getFecha().atZoneSameInstant(ZONA_LOCAL).toLocalDate().format(OUTPUT_DATE_FORMAT))
                        .cliente(cliente.getNombre())
                        .numeroCuenta(m.getCuenta().getNumeroCuenta())
                        .tipo(m.getCuenta().getTipoCuenta())
                        .saldoInicial(m.getCuenta().getSaldoInicial())
                        .estado(m.getCuenta().getEstado())
                        .movimiento(m.getValor())
                        .saldoDisponible(m.getSaldo())
                        .build())
                .toList();
    }

    private ClienteReplica resolverCliente(String ref) {
        String key = ref.trim();
        return clienteReplicaRepository.findById(key)
                .or(() -> clienteReplicaRepository.findByIdentificacion(key))
                .or(() -> clienteReplicaRepository.findFirstByNombreIgnoreCase(key))
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado: " + ref));
    }

    private DateRange parsearRangoFechas(String rango) {
        if (rango == null || rango.isBlank()) {
            throw new BusinessException("El parámetro 'fecha' es obligatorio (ejemplo: 2026-01-01,2026-12-31)");
        }

        String[] partes = rango.contains(",")
                ? rango.split(",")
                : rango.split("\\s+-\\s+|\\.\\.");

        if (partes.length != 2) {
            throw new BusinessException(
                    "Formato de rango de fechas inválido. Use 'YYYY-MM-DD,YYYY-MM-DD' o 'dd/MM/yyyy,dd/MM/yyyy'"
            );
        }

        LocalDate inicio = parsearFecha(partes[0].trim());
        LocalDate fin = parsearFecha(partes[1].trim());

        if (inicio.isAfter(fin)) {
            throw new BusinessException("La fecha inicial no puede ser posterior a la fecha final");
        }

        OffsetDateTime desde = inicio.atStartOfDay(ZONA_LOCAL).toOffsetDateTime();
        OffsetDateTime hasta = fin.atTime(LocalTime.MAX).atZone(ZONA_LOCAL).toOffsetDateTime();
        return new DateRange(desde, hasta);
    }

    private LocalDate parsearFecha(String texto) {
        for (DateTimeFormatter fmt : INPUT_FORMATS) {
            try {
                return LocalDate.parse(texto, fmt);
            } catch (DateTimeParseException ignored) {
            }
        }
        throw new BusinessException("Fecha inválida: '" + texto + "'. Use YYYY-MM-DD o dd/MM/yyyy");
    }

    private record DateRange(OffsetDateTime desde, OffsetDateTime hasta) {
    }
}