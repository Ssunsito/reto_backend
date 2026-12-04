package com.banco.clientes.domain;

import com.banco.clientes.domain.model.Cliente;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ClienteTest {

    @Test
    @DisplayName("F5: Entidad Cliente hereda de Persona y gestiona correctamente su estado y mayoría de edad")
    void debeGestionarHerenciaEstadoYMayoriaDeEdad() {
        Cliente cliente = Cliente.builder()
                .clienteId("CLI-100")
                .nombre("Jose Lema")
                .genero("Masculino")
                .edad(32)
                .identificacion("1710010011")
                .direccion("Otavalo sn y principal")
                .telefono("098254785")
                .contrasena("hash_bcrypt")
                .build();

        assertThat(cliente.getNombre()).isEqualTo("Jose Lema");
        assertThat(cliente.getIdentificacion()).isEqualTo("1710010011");
        assertThat(cliente.estaActivo()).isTrue();
        assertThat(cliente.esMayorDeEdad()).isTrue();

        cliente.desactivar();
        assertThat(cliente.estaActivo()).isFalse();

        cliente.activar();
        assertThat(cliente.estaActivo()).isTrue();

        cliente.setEdad(17);
        assertThat(cliente.esMayorDeEdad()).isFalse();
    }
}