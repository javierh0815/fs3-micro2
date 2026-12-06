package com.fullstack3.threads.controller;

import com.fullstack3.threads.dto.TemaRequestDTO;
import com.fullstack3.threads.dto.TemaResponseDTO;
import com.fullstack3.threads.exception.GlobalExceptionHandler;
import com.fullstack3.threads.exception.TemaNotFoundExceptionHandler;
import com.fullstack3.threads.service.TemaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TemasController.class)
@Import(GlobalExceptionHandler.class)
class TemasControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TemaService temaService;

    private TemaResponseDTO responseDTO;
    private TemaRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        responseDTO = new TemaResponseDTO(
                10L,
                201,
                "Duda con Spring Boot 4",
                5001,
                "Carlos Ruiz",
                1L,
                "Java",
                LocalDateTime.now(),
                LocalDateTime.now(),
                null
        );

        requestDTO = new TemaRequestDTO();
        requestDTO.setTitulo("Duda con Spring Boot 4");
        requestDTO.setCodUsuario(5001);
        requestDTO.setIdCategoria(1L);
    }

    @Test
    @DisplayName("GET /temas debe retornar 200 OK con lista de temas")
    void getAllTemas_retorna200() throws Exception {
        when(temaService.getAllTemas()).thenReturn(List.of(responseDTO));

        mockMvc.perform(get("/temas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].titulo").value("Duda con Spring Boot 4"));
    }

    @Test
    @DisplayName("GET /temas/{id} debe retornar 200 OK si existe y 400 si no existe")
    void getTemaById_casos() throws Exception {
        when(temaService.getTemaById(10L)).thenReturn(responseDTO);
        when(temaService.getTemaById(99L)).thenThrow(new TemaNotFoundExceptionHandler(99L));

        mockMvc.perform(get("/temas/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoTema").value(201));

        mockMvc.perform(get("/temas/99"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error en la solicitud"));
    }

    @Test
    @DisplayName("GET /temas/categoria/{idCategoria} debe retornar 200 OK")
    void getTemasByCategoria_retorna200() throws Exception {
        when(temaService.getTemasByCategoria(1L)).thenReturn(List.of(responseDTO));

        mockMvc.perform(get("/temas/categoria/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idCategoria").value(1));
    }

    @Test
    @DisplayName("POST /temas debe retornar 201 Created con datos válidos")
    void createTema_valido_retorna201() throws Exception {
        when(temaService.createTema(any(TemaRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/temas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idTema").value(10))
                .andExpect(jsonPath("$.nombreUsuario").value("Carlos Ruiz"));
    }

    @Test
    @DisplayName("POST /temas debe retornar 400 Bad Request cuando falla @Valid")
    void createTema_invalido_retorna400() throws Exception {
        TemaRequestDTO invalido = new TemaRequestDTO();
        invalido.setTitulo("ABC"); // Menor a 5 caracteres

        mockMvc.perform(post("/temas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.titulo").exists())
                .andExpect(jsonPath("$.errors.codUsuario").exists())
                .andExpect(jsonPath("$.errors.idCategoria").exists());

        verify(temaService, never()).createTema(any());
    }

    @Test
    @DisplayName("POST /temas debe retornar 503 Service Unavailable cuando usercontrol no responde")
    void createTema_usercontrolCaido_retorna503() throws Exception {
        when(temaService.createTema(any(TemaRequestDTO.class)))
                .thenThrow(new ResourceAccessException("Connection refused"));

        mockMvc.perform(post("/temas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("El servicio de usuarios no está disponible en este momento"));
    }

    @Test
    @DisplayName("PUT /temas/{id} debe retornar 200 OK al actualizar")
    void updateTema_valido_retorna200() throws Exception {
        when(temaService.updateTema(eq(10L), any(TemaRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(put("/temas/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idTema").value(10));
    }

    @Test
    @DisplayName("DELETE /temas/{id} debe retornar 204 No Content")
    void deleteTema_existente_retorna204() throws Exception {
        doNothing().when(temaService).deleteTema(10L);

        mockMvc.perform(delete("/temas/10"))
                .andExpect(status().isNoContent());
    }
}