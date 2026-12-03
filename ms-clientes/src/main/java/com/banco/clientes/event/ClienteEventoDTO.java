package com.banco.clientes.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClienteEventoDTO {

    private String eventId;
    private String eventType; // CLIENTE_CREADO | CLIENTE_ACTUALIZADO | CLIENTE_ELIMINADO
    private String clienteId;
    private String nombre;
    private String identificacion;
    private Boolean estado;
    private OffsetDateTime occurredAt;
}