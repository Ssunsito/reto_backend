package com.banco.cuentas.event;

import com.banco.cuentas.domain.model.ClienteReplica;
import com.banco.cuentas.domain.model.ProcessedEvent;
import com.banco.cuentas.repository.ClienteReplicaRepository;
import com.banco.cuentas.repository.CuentaRepository;
import com.banco.cuentas.repository.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClienteEventConsumer {

    private final ClienteReplicaRepository clienteReplicaRepository;
    private final CuentaRepository cuentaRepository;
    private final ProcessedEventRepository processedEventRepository;

    @RabbitListener(queues = "${app.rabbitmq.queue}")
    @Transactional
    public void consumirEventoCliente(ClienteEventoDTO evento) {
        if (evento == null || evento.getEventId() == null) {
            throw new IllegalArgumentException("Evento de cliente inválido o sin eventId");
        }

        if (processedEventRepository.existsById(evento.getEventId())) {
            log.info("Evento duplicado ignorado por idempotencia: eventId={}", evento.getEventId());
            return;
        }

        log.info("Procesando evento asíncrono {} para clienteId={}", evento.getEventType(), evento.getClienteId());

        switch (evento.getEventType()) {
            case "CLIENTE_CREADO", "CLIENTE_ACTUALIZADO" -> sincronizarCliente(evento);
            case "CLIENTE_ELIMINADO" -> manejarEliminacionCliente(evento.getClienteId());
            default -> log.warn("Tipo de evento desconocido: {}", evento.getEventType());
        }

        processedEventRepository.save(ProcessedEvent.builder()
                .eventId(evento.getEventId())
                .eventType(evento.getEventType())
                .build());
    }

    private void sincronizarCliente(ClienteEventoDTO evento) {
        ClienteReplica replica = clienteReplicaRepository.findById(evento.getClienteId())
                .orElseGet(() -> ClienteReplica.builder().clienteId(evento.getClienteId()).build());

        replica.setNombre(evento.getNombre());
        replica.setIdentificacion(evento.getIdentificacion());
        replica.setEstado(evento.getEstado() != null ? evento.getEstado() : Boolean.TRUE);
        clienteReplicaRepository.save(replica);
    }

    private void manejarEliminacionCliente(String clienteId) {
        clienteReplicaRepository.findById(clienteId).ifPresent(replica -> {
            if (cuentaRepository.existsByClienteClienteId(clienteId)) {
                replica.setEstado(Boolean.FALSE);
                clienteReplicaRepository.save(replica);
                log.info("ClienteReplica {} desactivado (mantiene historial de cuentas)", clienteId);
            } else {
                clienteReplicaRepository.delete(replica);
                log.info("ClienteReplica {} eliminado de proyección local", clienteId);
            }
        });
    }
}