package com.fullstack3.threads.service;

import com.fullstack3.threads.client.UsuarioClient;
import com.fullstack3.threads.dto.TemaRequestDTO;
import com.fullstack3.threads.dto.TemaResponseDTO;
import com.fullstack3.threads.dto.UsuarioExternoDTO;
import com.fullstack3.threads.exception.CategoriaNotFoundExceptionHandler;
import com.fullstack3.threads.exception.TemaNotFoundExceptionHandler;
import com.fullstack3.threads.model.Categoria;
import com.fullstack3.threads.model.Tema;
import com.fullstack3.threads.repository.CategoriaRepository;
import com.fullstack3.threads.repository.TemaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TemaServiceImplTest {

    @Mock
    private TemaRepository temaRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private UsuarioClient usuarioClient;

    @InjectMocks
    private TemaServiceImpl temaService;

    private Categoria categoriaAbierta;
    private Tema temaBase;
    private UsuarioExternoDTO usuarioActivo;
    private TemaRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        categoriaAbierta = new Categoria(1L, 101, "Java", LocalDateTime.now(), LocalDateTime.now(), null);

        temaBase = new Tema(
                10L,
                201,
                "Duda con Spring Boot 4",
                5001,
                "Carlos Ruiz",
                LocalDateTime.now(),
                LocalDateTime.now(),
                null,
                categoriaAbierta
        );

        usuarioActivo = new UsuarioExternoDTO();
        usuarioActivo.setIdUsuario(1L);
        usuarioActivo.setCodUsuario(5001);
        usuarioActivo.setNombreUsuario("Carlos Ruiz");
        usuarioActivo.setFlagActivo(true);

        requestDTO = new TemaRequestDTO();
        requestDTO.setTitulo("Duda con Spring Boot 4");
        requestDTO.setCodUsuario(5001);
        requestDTO.setIdCategoria(1L);
    }

    @Test
    @DisplayName("getAllTemas debe retornar todos los temas mapeados")
    void getAllTemas_retornaLista() {
        when(temaRepository.findAll()).thenReturn(List.of(temaBase));

        List<TemaResponseDTO> resultado = temaService.getAllTemas();

        assertEquals(1, resultado.size());
        assertEquals("Duda con Spring Boot 4", resultado.get(0).getTitulo());
        assertEquals("Java", resultado.get(0).getNombreCategoria());
    }

    @Test
    @DisplayName("getTemaById debe retornar DTO si existe y lanzar excepción si no")
    void getTemaById_casos() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(temaBase));
        when(temaRepository.findById(99L)).thenReturn(Optional.empty());

        TemaResponseDTO encontrado = temaService.getTemaById(10L);
        assertEquals(201, encontrado.getCodigoTema());

        assertThrows(TemaNotFoundExceptionHandler.class, () -> temaService.getTemaById(99L));
    }

    @Test
    @DisplayName("getTemasByCategoria debe retornar temas si la categoría existe")
    void getTemasByCategoria_exitoso() {
        when(categoriaRepository.existsById(1L)).thenReturn(true);
        when(temaRepository.findByCategoriaIdCategoria(1L)).thenReturn(List.of(temaBase));

        List<TemaResponseDTO> resultado = temaService.getTemasByCategoria(1L);

        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getIdCategoria());
    }

    @Test
    @DisplayName("getTemasByCategoria debe lanzar CategoriaNotFoundExceptionHandler si la categoría no existe")
    void getTemasByCategoria_categoriaInexistente() {
        when(categoriaRepository.existsById(99L)).thenReturn(false);

        assertThrows(CategoriaNotFoundExceptionHandler.class, () -> temaService.getTemasByCategoria(99L));
    }

    @Test
    @DisplayName("createTema debe crear tema validando categoría abierta y usuario activo")
    void createTema_exitoso() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaAbierta));
        when(usuarioClient.obtenerUsuarioPorCodigo(5001)).thenReturn(usuarioActivo);
        when(temaRepository.save(any(Tema.class))).thenReturn(temaBase);

        TemaResponseDTO resultado = temaService.createTema(requestDTO);

        assertNotNull(resultado);
        assertEquals("Carlos Ruiz", resultado.getNombreUsuario());
        assertEquals("Duda con Spring Boot 4", resultado.getTitulo());
        verify(temaRepository).save(any(Tema.class));
    }

    @Test
    @DisplayName("createTema debe lanzar IllegalStateException si la categoría está cerrada")
    void createTema_categoriaCerrada_lanzaExcepcion() {
        categoriaAbierta.setFechaCierre(LocalDateTime.now());
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaAbierta));

        assertThrows(IllegalStateException.class, () -> temaService.createTema(requestDTO));
        verify(usuarioClient, never()).obtenerUsuarioPorCodigo(any());
    }

    @Test
    @DisplayName("createTema debe lanzar IllegalStateException si el usuario es nulo o inactivo")
    void createTema_usuarioInactivo_lanzaExcepcion() {
        usuarioActivo.setFlagActivo(false);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaAbierta));
        when(usuarioClient.obtenerUsuarioPorCodigo(5001)).thenReturn(usuarioActivo);

        assertThrows(IllegalStateException.class, () -> temaService.createTema(requestDTO));
        verify(temaRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateTema debe actualizar título, categoría y usuario")
    void updateTema_exitoso() {
        Categoria nuevaCat = new Categoria(2L, 102, "Docker", LocalDateTime.now(), LocalDateTime.now(), null);
        TemaRequestDTO updateReq = new TemaRequestDTO();
        updateReq.setTitulo("Título actualizado");
        updateReq.setCodUsuario(5001);
        updateReq.setIdCategoria(2L);

        when(temaRepository.findById(10L)).thenReturn(Optional.of(temaBase));
        when(categoriaRepository.findById(2L)).thenReturn(Optional.of(nuevaCat));
        when(usuarioClient.obtenerUsuarioPorCodigo(5001)).thenReturn(usuarioActivo);
        when(temaRepository.save(any(Tema.class))).thenAnswer(inv -> inv.getArgument(0));

        TemaResponseDTO resultado = temaService.updateTema(10L, updateReq);

        assertEquals("Título actualizado", resultado.getTitulo());
        assertEquals(2L, resultado.getIdCategoria());
        assertEquals("Docker", resultado.getNombreCategoria());
    }

    @Test
    @DisplayName("deleteTema debe eliminar tema existente o lanzar excepción")
    void deleteTema_casos() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(temaBase));
        when(temaRepository.findById(99L)).thenReturn(Optional.empty());

        temaService.deleteTema(10L);
        verify(temaRepository).delete(temaBase);

        assertThrows(TemaNotFoundExceptionHandler.class, () -> temaService.deleteTema(99L));
    }
}