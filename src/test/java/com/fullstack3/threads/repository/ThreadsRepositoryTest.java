package com.fullstack3.threads.repository;

import com.fullstack3.threads.model.Categoria;
import com.fullstack3.threads.model.Comentario;
import com.fullstack3.threads.model.Tema;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:threadsrepo;MODE=Oracle;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ThreadsRepositoryTest {

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private TemaRepository temaRepository;

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private EntityManager entityManager;

    private Categoria categoriaAbierta;
    private Tema temaAbierto;
    private Comentario comentarioBase;

    @BeforeEach
    void setUp() {
        // Simulamos las secuencias/triggers de Oracle en H2
        entityManager.createNativeQuery("CREATE SEQUENCE IF NOT EXISTS seq_cod_categoria START WITH 100 INCREMENT BY 1").executeUpdate();
        entityManager.createNativeQuery("ALTER TABLE categorias ALTER COLUMN cod_categoria SET DEFAULT NEXT VALUE FOR seq_cod_categoria").executeUpdate();

        entityManager.createNativeQuery("CREATE SEQUENCE IF NOT EXISTS seq_cod_tema START WITH 200 INCREMENT BY 1").executeUpdate();
        entityManager.createNativeQuery("ALTER TABLE temas ALTER COLUMN cod_tema SET DEFAULT NEXT VALUE FOR seq_cod_tema").executeUpdate();

        entityManager.createNativeQuery("CREATE SEQUENCE IF NOT EXISTS seq_cod_comentario START WITH 300 INCREMENT BY 1").executeUpdate();
        entityManager.createNativeQuery("ALTER TABLE comentarios ALTER COLUMN cod_comentario SET DEFAULT NEXT VALUE FOR seq_cod_comentario").executeUpdate();

        comentarioRepository.deleteAll();
        temaRepository.deleteAll();
        categoriaRepository.deleteAll();

        Categoria cat = new Categoria();
        cat.setNombreCategoria("Arquitectura Microservicios");
        categoriaAbierta = categoriaRepository.saveAndFlush(cat);

        Tema tema = new Tema();
        tema.setTitulo("Comunicación entre Spring Boot 4");
        tema.setCodUsuario(5001);
        tema.setNombreUsuario("Carlos Ruiz");
        tema.setCategoria(categoriaAbierta);
        temaAbierto = temaRepository.saveAndFlush(tema);

        Comentario com = new Comentario();
        com.setContenido("Muy buen tema para debatir");
        com.setCodUsuario(5001);
        com.setNombreUsuario("Carlos Ruiz");
        com.setTema(temaAbierto);
        comentarioBase = comentarioRepository.saveAndFlush(com);
    }

    @Test
    @DisplayName("CategoriaRepository debe validar nombre ignorando mayúsculas, código generado y categorías abiertas")
    void categoriaRepository_consultas() {
        assertNotNull(categoriaAbierta.getIdCategoria());
        assertNotNull(categoriaAbierta.getCodigoCategoria());
        assertNotNull(categoriaAbierta.getFechaCreacion());

        assertTrue(categoriaRepository.existsByNombreCategoriaIgnoreCase("arquitectura microservicios"));
        assertFalse(categoriaRepository.existsByNombreCategoriaIgnoreCase("Inexistente"));

        assertTrue(categoriaRepository.existsByCodigoCategoria(categoriaAbierta.getCodigoCategoria()));
        Optional<Categoria> porCodigo = categoriaRepository.findByCodigoCategoria(categoriaAbierta.getCodigoCategoria());
        assertTrue(porCodigo.isPresent());
        assertEquals("Arquitectura Microservicios", porCodigo.get().getNombreCategoria());

        Categoria catCerrada = new Categoria();
        catCerrada.setNombreCategoria("Categoría Archivada");
        catCerrada.setFechaCierre(LocalDateTime.now());
        categoriaRepository.saveAndFlush(catCerrada);

        List<Categoria> abiertas = categoriaRepository.findByFechaCierreIsNull();
        assertEquals(1, abiertas.size());
        assertEquals("Arquitectura Microservicios", abiertas.get(0).getNombreCategoria());
    }

    @Test
    @DisplayName("TemaRepository debe buscar por código, categoría, usuario y temas abiertos")
    void temaRepository_consultas() {
        assertNotNull(temaAbierto.getIdTema());
        assertNotNull(temaAbierto.getCodigoTema());

        assertTrue(temaRepository.existsByCodigoTema(temaAbierto.getCodigoTema()));
        assertTrue(temaRepository.findByCodigoTema(temaAbierto.getCodigoTema()).isPresent());

        List<Tema> porCategoria = temaRepository.findByCategoriaIdCategoria(categoriaAbierta.getIdCategoria());
        assertEquals(1, porCategoria.size());
        assertEquals("Comunicación entre Spring Boot 4", porCategoria.get(0).getTitulo());

        List<Tema> porUsuario = temaRepository.findByCodUsuario(5001);
        assertEquals(1, porUsuario.size());

        List<Tema> abiertos = temaRepository.findByFechaCierreIsNull();
        assertEquals(1, abiertos.size());
    }

    @Test
    @DisplayName("ComentarioRepository debe buscar por código, tema y usuario")
    void comentarioRepository_consultas() {
        assertNotNull(comentarioBase.getIdComentario());
        assertNotNull(comentarioBase.getCodigoComentario());

        assertTrue(comentarioRepository.existsByCodigoComentario(comentarioBase.getCodigoComentario()));
        assertTrue(comentarioRepository.findByCodigoComentario(comentarioBase.getCodigoComentario()).isPresent());

        List<Comentario> porTema = comentarioRepository.findByTemaIdTema(temaAbierto.getIdTema());
        assertEquals(1, porTema.size());
        assertEquals("Muy buen tema para debatir", porTema.get(0).getContenido());

        List<Comentario> porUsuario = comentarioRepository.findByCodUsuario(5001);
        assertEquals(1, porUsuario.size());
    }
}