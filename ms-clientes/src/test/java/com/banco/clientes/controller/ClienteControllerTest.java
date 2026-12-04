package com.banco.clientes.controller;

import com.banco.clientes.dto.ClienteRequestDTO;
import com.banco.clientes.dto.ClienteResponseDTO;
import com.banco.clientes.exception.ResourceNotFoundException;
import com.banco.clientes.service.ClienteService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ClienteController.class)
class ClienteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ClienteService clienteService;

    @Test
    @DisplayName("Endpoint GET /api/clientes retorna 200 y listado de clientes")
    void debeListarClientes() throws Exception {
        ClienteResponseDTO dto = ClienteResponseDTO.builder()
                .id(1L)
                .clienteId("CLI-001")
                .nombre("Jose Lema")
                .identificacion("1710010011")
                .estado(true)
                .build();

        when(clienteService.listarTodos()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/clientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clienteId").value("CLI-001"))
                .andExpect(jsonPath("$[0].nombre").value("Jose Lema"));
    }

    @Test
    @DisplayName("Endpoint POST /api/clientes retorna 201 cuando los datos son válidos")
    void debeCrearClienteRetornando201() throws Exception {
        ClienteRequestDTO request = ClienteRequestDTO.builder()
                .clienteId("CLI-200")
                .nombre("Pedro Ruiz")
                .genero("Masculino")
                .edad(31)
                .identificacion("1710077788")
                .direccion("Av. 6 de Diciembre")
                .telefono("0994445566")
                .contrasena("clave123")
                .estado(true)
                .build();

        ClienteResponseDTO response = ClienteResponseDTO.builder()
                .id(5L)
                .clienteId("CLI-200")
                .nombre("Pedro Ruiz")
                .estado(true)
                .build();

        when(clienteService.crear(any(ClienteRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clienteId").value("CLI-200"))
                .andExpect(jsonPath("$.contrasena").doesNotExist());
    }

    @Test
    @DisplayName("Endpoint GET /api/clientes/{id} retorna 404 cuando el cliente no existe")
    void debeRetornar404CuandoClienteNoExiste() throws Exception {
        when(clienteService.obtenerPorIdentificador("NO-EXISTE"))
                .thenThrow(new ResourceNotFoundException("Cliente no encontrado con identificador: NO-EXISTE"));

        mockMvc.perform(get("/api/clientes/NO-EXISTE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso no encontrado"));
    }
}