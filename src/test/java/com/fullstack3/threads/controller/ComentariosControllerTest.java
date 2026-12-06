package com.fullstack3.threads.controller;

import com.fullstack3.threads.dto.ComentarioRequestDTO;
import com.fullstack3.threads.dto.ComentarioResponseDTO;
import com.fullstack3.threads.exception.ComentarioNotFoundExceptionHandler;
import com.fullstack3.threads.exception.GlobalExceptionHandler;
import com.fullstack3.threads.service.ComentarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ComentariosController.class)
@Import(GlobalExceptionHandler.class)
class ComentariosControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ComentarioService comentarioService;

    private ComentarioResponseDTO responseDTO;
    private ComentarioRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        responseDTO = new ComentarioResponseDTO(
                100L,
                301,
                "Excelente aporte",
                5001,
                "Carlos Ruiz",
                10L,
                "Hilo de prueba",
                LocalDateTime.now(),
                LocalDateTime.now(),
                null
        );

        requestDTO = new ComentarioRequestDTO();
        requestDTO.setContenido("Excelente aporte");
        requestDTO.setCodUsuario(5001);
        requestDTO.setIdTema(10L);
    }

    @Test
    @DisplayName("GET /comentarios debe retornar 200 OK con todos los comentarios")
    void getAllComentarios_retorna200() throws Exception {
        when(comentarioService.getAllComentarios()).thenReturn(List.of(responseDTO));

        mockMvc.perform(get("/comentarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].contenido").value("Excelente aporte"));
    }

    @Test
    @DisplayName("GET /comentarios/{id} debe retornar 200 OK si existe y 400 si no")
    void getComentarioById_casos() throws Exception {
        when(comentarioService.getComentarioById(100L)).thenReturn(responseDTO);
        when(comentarioService.getComentarioById(999L)).thenThrow(new ComentarioNotFoundExceptionHandler(999L));

        mockMvc.perform(get("/comentarios/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoComentario").value(301));

        mockMvc.perform(get("/comentarios/999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error en la solicitud"));
    }

    @Test
    @DisplayName("GET /comentarios/tema/{idTema} debe retornar 200 OK")
    void getComentariosByTema_retorna200() throws Exception {
        when(comentarioService.getComentariosByTema(10L)).thenReturn(List.of(responseDTO));

        mockMvc.perform(get("/comentarios/tema/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idTema").value(10));
    }

    @Test
    @DisplayName("POST /comentarios debe retornar 201 Created con datos válidos")
    void createComentario_valido_retorna201() throws Exception {
        when(comentarioService.createComentario(any(ComentarioRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/comentarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idComentario").value(100))
                .andExpect(jsonPath("$.nombreUsuario").value("Carlos Ruiz"));
    }

    @Test
    @DisplayName("POST /comentarios debe retornar 400 Bad Request cuando falla @Valid")
    void createComentario_invalido_retorna400() throws Exception {
        ComentarioRequestDTO invalido = new ComentarioRequestDTO();
        invalido.setContenido(""); // Vacío

        mockMvc.perform(post("/comentarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.contenido").exists())
                .andExpect(jsonPath("$.errors.codUsuario").exists())
                .andExpect(jsonPath("$.errors.idTema").exists());

        verify(comentarioService, never()).createComentario(any());
    }

    @Test
    @DisplayName("PUT /comentarios/{id} debe retornar 200 OK al actualizar")
    void updateComentario_valido_retorna200() throws Exception {
        when(comentarioService.updateComentario(eq(100L), any(ComentarioRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(put("/comentarios/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idComentario").value(100));
    }

    @Test
    @DisplayName("DELETE /comentarios/{id} debe retornar 204 No Content")
    void deleteComentario_existente_retorna204() throws Exception {
        doNothing().when(comentarioService).deleteComentario(100L);

        mockMvc.perform(delete("/comentarios/100"))
                .andExpect(status().isNoContent());
    }
}