package com.fullstack3.threads.service;

import com.fullstack3.threads.dto.CategoriaRequestDTO;
import com.fullstack3.threads.dto.CategoriaResponseDTO;
import com.fullstack3.threads.exception.CategoriaAlreadyExists;
import com.fullstack3.threads.exception.CategoriaNotFoundExceptionHandler;
import com.fullstack3.threads.model.Categoria;
import com.fullstack3.threads.repository.CategoriaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceImplTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private CategoriaServiceImpl categoriaService;

    private Categoria categoriaBase;
    private CategoriaRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        categoriaBase = new Categoria(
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
    @DisplayName("getAllCategorias debe retornar lista mapeada de CategoriaResponseDTO")
    void getAllCategorias_retornaLista() {
        Categoria segunda = new Categoria(2L, 102, "Bases de Datos", LocalDateTime.now(), LocalDateTime.now(), null);
        when(categoriaRepository.findAll()).thenReturn(Arrays.asList(categoriaBase, segunda));

        List<CategoriaResponseDTO> resultado = categoriaService.getAllCategorias();

        assertEquals(2, resultado.size());
        assertEquals("Programación Java", resultado.get(0).getNombreCategoria());
        assertEquals("Bases de Datos", resultado.get(1).getNombreCategoria());
        verify(categoriaRepository).findAll();
    }

    @Test
    @DisplayName("getCategoriaById debe retornar DTO cuando el ID existe")
    void getCategoriaById_existente_retornaDTO() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaBase));

        CategoriaResponseDTO resultado = categoriaService.getCategoriaById(1L);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getIdCategoria());
        assertEquals(101, resultado.getCodigoCategoria());
        assertEquals("Programación Java", resultado.getNombreCategoria());
    }

    @Test
    @DisplayName("getCategoriaById debe lanzar CategoriaNotFoundExceptionHandler cuando no existe")
    void getCategoriaById_inexistente_lanzaExcepcion() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(CategoriaNotFoundExceptionHandler.class, () -> categoriaService.getCategoriaById(99L));
    }

    @Test
    @DisplayName("createCategoria debe guardar y retornar DTO cuando el nombre no existe")
    void createCategoria_exitoso() {
        when(categoriaRepository.existsByNombreCategoriaIgnoreCase("Programación Java")).thenReturn(false);
        when(categoriaRepository.save(any(Categoria.class))).thenReturn(categoriaBase);

        CategoriaResponseDTO resultado = categoriaService.createCategoria(requestDTO);

        assertNotNull(resultado);
        assertEquals("Programación Java", resultado.getNombreCategoria());
        verify(categoriaRepository).save(any(Categoria.class));
    }

    @Test
    @DisplayName("createCategoria debe lanzar CategoriaAlreadyExists cuando ya existe el nombre")
    void createCategoria_duplicada_lanzaExcepcion() {
        when(categoriaRepository.existsByNombreCategoriaIgnoreCase("Programación Java")).thenReturn(true);

        assertThrows(CategoriaAlreadyExists.class, () -> categoriaService.createCategoria(requestDTO));
        verify(categoriaRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateCategoria debe actualizar nombre y retornar DTO")
    void updateCategoria_exitoso() {
        CategoriaRequestDTO updateReq = new CategoriaRequestDTO();
        updateReq.setNombreCategoria("Spring Boot 4");

        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaBase));
        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(inv -> inv.getArgument(0));

        CategoriaResponseDTO resultado = categoriaService.updateCategoria(1L, updateReq);

        assertEquals("Spring Boot 4", resultado.getNombreCategoria());
        verify(categoriaRepository).save(categoriaBase);
    }

    @Test
    @DisplayName("updateCategoria debe lanzar CategoriaNotFoundExceptionHandler si no existe")
    void updateCategoria_inexistente_lanzaExcepcion() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(CategoriaNotFoundExceptionHandler.class, () -> categoriaService.updateCategoria(99L, requestDTO));
    }

    @Test
    @DisplayName("deleteCategoria debe eliminar cuando la categoría existe")
    void deleteCategoria_exitoso() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaBase));

        categoriaService.deleteCategoria(1L);

        verify(categoriaRepository).delete(categoriaBase);
    }

    @Test
    @DisplayName("deleteCategoria debe lanzar CategoriaNotFoundExceptionHandler si no existe")
    void deleteCategoria_inexistente_lanzaExcepcion() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(CategoriaNotFoundExceptionHandler.class, () -> categoriaService.deleteCategoria(99L));
        verify(categoriaRepository, never()).delete(any());
    }
}