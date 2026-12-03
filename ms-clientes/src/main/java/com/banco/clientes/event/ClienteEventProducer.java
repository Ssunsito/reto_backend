package com.banco.clientes.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClienteEventProducer {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-key.creado}")
    private String routingKeyCreado;

    @Value("${app.rabbitmq.routing-key.actualizado}")
    private String routingKeyActualizado;

    @Value("${app.rabbitmq.routing-key.eliminado}")
    private String routingKeyEliminado;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onClienteEvento(ClienteEventoDTO evento) {
        String routingKey = switch (evento.getEventType()) {
            case "CLIENTE_CREADO" -> routingKeyCreado;
            case "CLIENTE_ACTUALIZADO" -> routingKeyActualizado;
            case "CLIENTE_ELIMINADO" -> routingKeyEliminado;
            default -> throw new IllegalArgumentException("Tipo de evento no soportado: " + evento.getEventType());
        };

        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, evento);
            log.info("Evento {} publicado en exchange '{}' con routingKey '{}' para clienteId={}",
                    evento.getEventId(), exchange, routingKey, evento.getClienteId());
        } catch (Exception ex) {
            log.error("Error publicando evento {} para clienteId={} en RabbitMQ",
                    evento.getEventId(), evento.getClienteId(), ex);
        }
    }
}