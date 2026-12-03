package com.banco.cuentas.event;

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
    private String eventType;
    private String clienteId;
    private String nombre;
    private String identificacion;
    private Boolean estado;
    private OffsetDateTime occurredAt;
}