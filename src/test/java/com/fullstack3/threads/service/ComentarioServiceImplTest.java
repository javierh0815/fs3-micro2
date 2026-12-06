package com.fullstack3.threads.service;

import com.fullstack3.threads.client.UsuarioClient;
import com.fullstack3.threads.dto.ComentarioRequestDTO;
import com.fullstack3.threads.dto.ComentarioResponseDTO;
import com.fullstack3.threads.dto.UsuarioExternoDTO;
import com.fullstack3.threads.exception.ComentarioNotFoundExceptionHandler;
import com.fullstack3.threads.exception.TemaNotFoundExceptionHandler;
import com.fullstack3.threads.model.Categoria;
import com.fullstack3.threads.model.Comentario;
import com.fullstack3.threads.model.Tema;
import com.fullstack3.threads.repository.ComentarioRepository;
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
class ComentarioServiceImplTest {

    @Mock
    private ComentarioRepository comentarioRepository;

    @Mock
    private TemaRepository temaRepository;

    @Mock
    private UsuarioClient usuarioClient;

    @InjectMocks
    private ComentarioServiceImpl comentarioService;

    private Tema temaAbierto;
    private Comentario comentarioBase;
    private UsuarioExternoDTO usuarioActivo;
    private ComentarioRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        Categoria cat = new Categoria(1L, 101, "Java", LocalDateTime.now(), LocalDateTime.now(), null);
        temaAbierto = new Tema(10L, 201, "Hilo de prueba", 5001, "Carlos Ruiz", LocalDateTime.now(), LocalDateTime.now(), null, cat);

        comentarioBase = new Comentario(
                100L,
                301,
                "Excelente aporte",
                5001,
                "Carlos Ruiz",
                LocalDateTime.now(),
                LocalDateTime.now(),
                null,
                temaAbierto
        );

        usuarioActivo = new UsuarioExternoDTO();
        usuarioActivo.setIdUsuario(1L);
        usuarioActivo.setCodUsuario(5001);
        usuarioActivo.setNombreUsuario("Carlos Ruiz");
        usuarioActivo.setFlagActivo(true);

        requestDTO = new ComentarioRequestDTO();
        requestDTO.setContenido("Excelente aporte");
        requestDTO.setCodUsuario(5001);
        requestDTO.setIdTema(10L);
    }

    @Test
    @DisplayName("getAllComentarios debe retornar lista mapeada")
    void getAllComentarios_retornaLista() {
        when(comentarioRepository.findAll()).thenReturn(List.of(comentarioBase));

        List<ComentarioResponseDTO> resultado = comentarioService.getAllComentarios();

        assertEquals(1, resultado.size());
        assertEquals("Excelente aporte", resultado.get(0).getContenido());
        assertEquals("Hilo de prueba", resultado.get(0).getTituloTema());
    }

    @Test
    @DisplayName("getComentarioById debe retornar DTO o lanzar ComentarioNotFoundExceptionHandler")
    void getComentarioById_casos() {
        when(comentarioRepository.findById(100L)).thenReturn(Optional.of(comentarioBase));
        when(comentarioRepository.findById(999L)).thenReturn(Optional.empty());

        ComentarioResponseDTO encontrado = comentarioService.getComentarioById(100L);
        assertEquals(301, encontrado.getCodigoComentario());

        assertThrows(ComentarioNotFoundExceptionHandler.class, () -> comentarioService.getComentarioById(999L));
    }

    @Test
    @DisplayName("getComentariosByTema debe retornar comentarios si el tema existe")
    void getComentariosByTema_exitoso() {
        when(temaRepository.existsById(10L)).thenReturn(true);
        when(comentarioRepository.findByTemaIdTema(10L)).thenReturn(List.of(comentarioBase));

        List<ComentarioResponseDTO> resultado = comentarioService.getComentariosByTema(10L);

        assertEquals(1, resultado.size());
        assertEquals(10L, resultado.get(0).getIdTema());
    }

    @Test
    @DisplayName("getComentariosByTema debe lanzar TemaNotFoundExceptionHandler si el tema no existe")
    void getComentariosByTema_temaInexistente() {
        when(temaRepository.existsById(99L)).thenReturn(false);

        assertThrows(TemaNotFoundExceptionHandler.class, () -> comentarioService.getComentariosByTema(99L));
    }

    @Test
    @DisplayName("createComentario debe persistir comentario cuando el tema está abierto y el usuario activo")
    void createComentario_exitoso() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(temaAbierto));
        when(usuarioClient.obtenerUsuarioPorCodigo(5001)).thenReturn(usuarioActivo);
        when(comentarioRepository.save(any(Comentario.class))).thenReturn(comentarioBase);

        ComentarioResponseDTO resultado = comentarioService.createComentario(requestDTO);

        assertNotNull(resultado);
        assertEquals("Excelente aporte", resultado.getContenido());
        assertEquals("Carlos Ruiz", resultado.getNombreUsuario());
        verify(comentarioRepository).save(any(Comentario.class));
    }

    @Test
    @DisplayName("createComentario debe lanzar IllegalStateException si el tema está cerrado")
    void createComentario_temaCerrado_lanzaExcepcion() {
        temaAbierto.setFechaCierre(LocalDateTime.now());
        when(temaRepository.findById(10L)).thenReturn(Optional.of(temaAbierto));

        assertThrows(IllegalStateException.class, () -> comentarioService.createComentario(requestDTO));
        verify(usuarioClient, never()).obtenerUsuarioPorCodigo(any());
    }

    @Test
    @DisplayName("createComentario debe lanzar IllegalStateException si el usuario no existe o está inactivo")
    void createComentario_usuarioInactivo_lanzaExcepcion() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(temaAbierto));
        when(usuarioClient.obtenerUsuarioPorCodigo(5001)).thenReturn(null);

        assertThrows(IllegalStateException.class, () -> comentarioService.createComentario(requestDTO));
        verify(comentarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateComentario debe actualizar contenido, tema y snapshot de usuario")
    void updateComentario_exitoso() {
        Tema nuevoTema = new Tema(20L, 202, "Nuevo Hilo", 5001, "Carlos Ruiz", LocalDateTime.now(), LocalDateTime.now(), null, temaAbierto.getCategoria());
        ComentarioRequestDTO updateReq = new ComentarioRequestDTO();
        updateReq.setContenido("Comentario editado");
        updateReq.setCodUsuario(5001);
        updateReq.setIdTema(20L);

        when(comentarioRepository.findById(100L)).thenReturn(Optional.of(comentarioBase));
        when(temaRepository.findById(20L)).thenReturn(Optional.of(nuevoTema));
        when(usuarioClient.obtenerUsuarioPorCodigo(5001)).thenReturn(usuarioActivo);
        when(comentarioRepository.save(any(Comentario.class))).thenAnswer(inv -> inv.getArgument(0));

        ComentarioResponseDTO resultado = comentarioService.updateComentario(100L, updateReq);

        assertEquals("Comentario editado", resultado.getContenido());
        assertEquals(20L, resultado.getIdTema());
        assertEquals("Nuevo Hilo", resultado.getTituloTema());
    }

    @Test
    @DisplayName("deleteComentario debe eliminar comentario existente o lanzar excepción")
    void deleteComentario_casos() {
        when(comentarioRepository.findById(100L)).thenReturn(Optional.of(comentarioBase));
        when(comentarioRepository.findById(999L)).thenReturn(Optional.empty());

        comentarioService.deleteComentario(100L);
        verify(comentarioRepository).delete(comentarioBase);

        assertThrows(ComentarioNotFoundExceptionHandler.class, () -> comentarioService.deleteComentario(999L));
    }
}