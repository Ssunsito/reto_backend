package com.banco.clientes.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI clientesOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Microservicio de Clientes (Persona / Cliente)")
                        .version("1.0.0")
                        .description("Gestión CRUD de clientes y publicación de eventos de dominio hacia RabbitMQ"));
    }
}