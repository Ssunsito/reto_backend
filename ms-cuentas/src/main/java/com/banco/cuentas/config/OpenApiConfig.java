package com.banco.cuentas.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI cuentasOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Microservicio de Cuentas, Movimientos y Reportes")
                        .version("1.0.0")
                        .description("Gestión de cuentas bancarias, transacciones de saldo, reportes y sincronización asíncrona"));
    }
}