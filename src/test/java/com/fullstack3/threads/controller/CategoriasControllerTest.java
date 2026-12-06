package com.fullstack3.threads.controller;

import com.fullstack3.threads.dto.CategoriaRequestDTO;
import com.fullstack3.threads.dto.CategoriaResponseDTO;
import com.fullstack3.threads.exception.CategoriaAlreadyExists;
import com.fullstack3.threads.exception.CategoriaNotFoundExceptionHandler;
import com.fullstack3.threads.exception.GlobalExceptionHandler;
import com.fullstack3.threads.service.CategoriaService;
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

@WebMvcTest(CategoriasController.class)
@Import(GlobalExceptionHandler.class)
class CategoriasControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CategoriaService categoriaService;

    private CategoriaResponseDTO responseDTO;
    private CategoriaRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        responseDTO = new CategoriaResponseDTO(
                1L,
                101,
                "Programación Java",
                LocalDateTime.now(),
                LocalDateTime.now(),
                null
        );

        requestDTO = new CategoriaRequestDTO();
        requestDTO.setNombreCategoria("Programación Java");
    }

    @Test
    @DisplayName("GET /categorias debe retornar 200 OK con la lista de categorías")
    void getAllCategorias_retorna200() throws Exception {
        when(categoriaService.getAllCategorias()).thenReturn(List.of(responseDTO));

        mockMvc.perform(get("/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idCategoria").value(1))
                .andExpect(jsonPath("$[0].nombreCategoria").value("Programación Java"));
    }

    @Test
    @DisplayName("GET /categorias/{id} debe retornar 200 OK si existe")
    void getCategoriaById_existente_retorna200() throws Exception {
        when(categoriaService.getCategoriaById(1L)).thenReturn(responseDTO);

        mockMvc.perform(get("/categorias/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoCategoria").value(101))
                .andExpect(jsonPath("$.nombreCategoria").value("Programación Java"));
    }

    @Test
    @DisplayName("GET /categorias/{id} debe retornar 400 Bad Request cuando lanza RuntimeException")
    void getCategoriaById_inexistente_retorna400() throws Exception {
        when(categoriaService.getCategoriaById(99L))
                .thenThrow(new CategoriaNotFoundExceptionHandler(99L));

        mockMvc.perform(get("/categorias/99"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error en la solicitud"));
    }

    @Test
    @DisplayName("POST /categorias debe retornar 201 Created con datos válidos")
    void createCategoria_valido_retorna201() throws Exception {
        when(categoriaService.createCategoria(any(CategoriaRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idCategoria").value(1))
                .andExpect(jsonPath("$.nombreCategoria").value("Programación Java"));
    }

    @Test
    @DisplayName("POST /categorias debe retornar 400 Bad Request cuando falla @Valid")
    void createCategoria_invalido_retorna400() throws Exception {
        CategoriaRequestDTO invalido = new CategoriaRequestDTO();
        invalido.setNombreCategoria("AB"); // Menos de 3 caracteres

        mockMvc.perform(post("/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validación fallida: Verifique los datos ingresados"))
                .andExpect(jsonPath("$.errors.nombreCategoria").exists());

        verify(categoriaService, never()).createCategoria(any());
    }

    @Test
    @DisplayName("POST /categorias debe retornar 400 Bad Request si la categoría ya existe")
    void createCategoria_duplicada_retorna400() throws Exception {
        when(categoriaService.createCategoria(any(CategoriaRequestDTO.class)))
                .thenThrow(new CategoriaAlreadyExists("Programación Java"));

        mockMvc.perform(post("/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error en la solicitud"));
    }

    @Test
    @DisplayName("PUT /categorias/{id} debe retornar 200 OK al actualizar")
    void updateCategoria_valido_retorna200() throws Exception {
        when(categoriaService.updateCategoria(eq(1L), any(CategoriaRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(put("/categorias/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreCategoria").value("Programación Java"));
    }

    @Test
    @DisplayName("DELETE /categorias/{id} debe retornar 204 No Content")
    void deleteCategoria_existente_retorna204() throws Exception {
        doNothing().when(categoriaService).deleteCategoria(1L);

        mockMvc.perform(delete("/categorias/1"))
                .andExpect(status().isNoContent());

        verify(categoriaService).deleteCategoria(1L);
    }
}