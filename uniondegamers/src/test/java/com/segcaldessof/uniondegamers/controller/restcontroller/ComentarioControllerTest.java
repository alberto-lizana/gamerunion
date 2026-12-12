package com.segcaldessof.uniondegamers.controller.restcontroller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.segcaldessof.uniondegamers.dto.ComentarioCrearRequestDto;
import com.segcaldessof.uniondegamers.dto.ComentarioModificarRequestDto;
import com.segcaldessof.uniondegamers.dto.ComentarioResponseDto;
import com.segcaldessof.uniondegamers.service.ComentarioService;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(ComentarioController.class)
@AutoConfigureMockMvc(addFilters = false)
class ComentarioControllerTest {

    private static final String BASE = "/api/comentario";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ComentarioService comentarioService;

    private final Authentication authentication = new UsernamePasswordAuthenticationToken("usuario123", "clave");

    private ComentarioResponseDto comentario(Long id, String contenido) {
        return ComentarioResponseDto
            .builder()
                .id(id)
                .contenido(contenido)
                .eventoId(5L)
                .fechaCreacion(LocalDateTime.of(2026, 1, 15, 10, 30))
            .build();
    }


    @Test
    void obtenerTodos_RetornaOkConPaginaDeComentarios() throws Exception {

        Page<ComentarioResponseDto> pagina = new PageImpl<>(
            List.of(comentario(1L, "Primer comentario"), comentario(2L, "Segundo comentario")),
            PageRequest.of(0, 10),
            2
        );

        when(comentarioService.obtenerTodos(any(Pageable.class))).thenReturn(pagina);

        mockMvc.perform(get(BASE + "/obtener-todos"))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.content.length()").value(2))
            .andExpect(jsonPath("$.content[0].id").value(1))
            .andExpect(jsonPath("$.content[0].contenido").value("Primer comentario"))
            .andExpect(jsonPath("$.content[1].id").value(2))
            .andExpect(jsonPath("$.totalElements").value(2));
    }


    @Test
    void obtenerTodos_SinParametros_UsaPaginacionPorDefecto() throws Exception {

        when(comentarioService.obtenerTodos(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get(BASE + "/obtener-todos"))
            .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(comentarioService).obtenerTodos(captor.capture());

        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(0);
        assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "fechaCreacion"));
    }


    @Test
    void obtenerTodos_ConParametros_UsaLaPaginacionIndicada() throws Exception {

        when(comentarioService.obtenerTodos(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get(BASE + "/obtener-todos")
            .param("page", "2")
            .param("size", "5")
            .param("sort", "id,asc"))
            .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(comentarioService).obtenerTodos(captor.capture());

        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(5);
        assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "id"));
    }


    @Test
    void obtenerTodos_SinComentarios_RetornaPaginaVacia() throws Exception {

        when(comentarioService.obtenerTodos(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        mockMvc.perform(get(BASE + "/obtener-todos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isEmpty())
            .andExpect(jsonPath("$.totalElements").value(0));
    }


    @Test
    void obtenerPorId_IdValido_RetornaOkConElComentario() throws Exception {

        when(comentarioService.obtenerPorId(1L)).thenReturn(comentario(1L, "Un comentario"));

        mockMvc.perform(get(BASE + "/obtener-1"))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.contenido").value("Un comentario"))
            .andExpect(jsonPath("$.eventoId").value(5))
            .andExpect(jsonPath("$.escritorComentario").doesNotExist())
            .andExpect(jsonPath("$.fechaModificacion").doesNotExist());

        verify(comentarioService).obtenerPorId(1L);
    }


    @Test
    void obtenerPorId_IdNoNumerico_RetornaBadRequest() throws Exception {

        mockMvc.perform(get(BASE + "/obtener-abc"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(comentarioService);
    }


    @Test
    void obtenerPorEventoId_RetornaOkConComentariosDelEvento() throws Exception {

        Page<ComentarioResponseDto> pagina = new PageImpl<>(
            List.of(comentario(1L, "Comentario del evento")),
            PageRequest.of(0, 20),
            1
        );

        when(comentarioService.obtenerPorEventoId(any(Long.class), any(Pageable.class)))
            .thenReturn(pagina);

        mockMvc.perform(get(BASE + "/obtener-por-evento-5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].eventoId").value(5));

        verify(comentarioService).obtenerPorEventoId(any(Long.class), any(Pageable.class));
    }


    @Test
    void obtenerPorEventoId_EnviaElIdYLaPaginacionAlServicio() throws Exception {

        when(comentarioService.obtenerPorEventoId(any(Long.class), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get(BASE + "/obtener-por-evento-5")
            .param("page", "1")
            .param("size", "3"))
            .andExpect(status().isOk());

        ArgumentCaptor<Long> idCaptor = ArgumentCaptor.forClass(Long.class);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(comentarioService).obtenerPorEventoId(idCaptor.capture(), pageableCaptor.capture());

        assertThat(idCaptor.getValue()).isEqualTo(5L);
        assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(3);
    }


    @Test
    void obtenerPorEventoId_IdNoNumerico_RetornaBadRequest() throws Exception {

        mockMvc.perform(get(BASE + "/obtener-por-evento-abc"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(comentarioService);
    }


    @Test
    void crear_DatosValidos_RetornaCreated() throws Exception {

        ComentarioCrearRequestDto request = new ComentarioCrearRequestDto(5L, "Buen evento");

        when(comentarioService.crear(request, authentication))
            .thenReturn(comentario(10L, "Buen evento"));

        mockMvc.perform(post(BASE + "/crear")
            .principal(authentication)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.contenido").value("Buen evento"));

        verify(comentarioService).crear(request, authentication);
    }


    @Test
    void crear_ContenidoDeMilCaracteres_RetornaCreated() throws Exception {

        String contenidoLimite = "a".repeat(1000);
        ComentarioCrearRequestDto request = new ComentarioCrearRequestDto(5L, contenidoLimite);

        when(comentarioService.crear(request, authentication))
            .thenReturn(comentario(10L, contenidoLimite));

        mockMvc.perform(post(BASE + "/crear")
            .principal(authentication)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated());
    }


    @Test
    void crear_EventoIdNulo_RetornaBadRequest() throws Exception {

        String request = """
            {
                "contenido": "Buen evento"
            }
            """;

        mockMvc.perform(post(BASE + "/crear")
            .principal(authentication)
            .contentType(MediaType.APPLICATION_JSON)
            .content(request))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(comentarioService);
    }


    @Test
    void crear_ContenidoVacio_RetornaBadRequest() throws Exception {

        String request = """
            {
                "eventoId": 5,
                "contenido": ""
            }
            """;

        mockMvc.perform(post(BASE + "/crear")
            .principal(authentication)
            .contentType(MediaType.APPLICATION_JSON)
            .content(request))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(comentarioService);
    }


    @Test
    void crear_ContenidoSoloEspacios_RetornaBadRequest() throws Exception {

        String request = """
            {
                "eventoId": 5,
                "contenido": "     "
            }
            """;

        mockMvc.perform(post(BASE + "/crear")
            .principal(authentication)
            .contentType(MediaType.APPLICATION_JSON)
            .content(request))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(comentarioService);
    }


    @Test
    void crear_ContenidoMuyLargo_RetornaBadRequest() throws Exception {

        ComentarioCrearRequestDto request =
            new ComentarioCrearRequestDto(5L, "a".repeat(1001));

        mockMvc.perform(post(BASE + "/crear")
            .principal(authentication)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(comentarioService);
    }


    @Test
    void crear_SinCuerpo_RetornaBadRequest() throws Exception {

        mockMvc.perform(post(BASE + "/crear")
            .principal(authentication)
            .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(comentarioService);
    }


    @Test
    void modificar_DatosValidos_RetornaOk() throws Exception {

        ComentarioModificarRequestDto request = new ComentarioModificarRequestDto(10L, "Comentario editado");

        when(comentarioService.modificar(request, authentication))
            .thenReturn(comentario(10L, "Comentario editado"));

        mockMvc.perform(put(BASE + "/modificar")
            .principal(authentication)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.contenido").value("Comentario editado"));

        verify(comentarioService).modificar(request, authentication);
    }


    @Test
    void modificar_ComentarioIdNulo_RetornaBadRequest() throws Exception {

        String request = """
            {
                "contenido": "Comentario editado"
            }
            """;

        mockMvc.perform(put(BASE + "/modificar")
            .principal(authentication)
            .contentType(MediaType.APPLICATION_JSON)
            .content(request))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(comentarioService);
    }


    @Test
    void modificar_ContenidoVacio_RetornaBadRequest() throws Exception {

        String request = """
            {
                "comentarioId": 10,
                "contenido": ""
            }
            """;

        mockMvc.perform(put(BASE + "/modificar")
            .principal(authentication)
            .contentType(MediaType.APPLICATION_JSON)
            .content(request))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(comentarioService);
    }


    @Test
    void modificar_SinCuerpo_RetornaBadRequest() throws Exception {

        mockMvc.perform(put(BASE + "/modificar")
            .principal(authentication)
            .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(comentarioService);
    }


    @Test
    void eliminar_IdValido_RetornaNoContent() throws Exception {

        mockMvc.perform(delete(BASE + "/eliminar-1"))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

        verify(comentarioService).eliminar(1L);
    }


    @Test
    void eliminar_IdNoNumerico_RetornaBadRequest() throws Exception {

        mockMvc.perform(delete(BASE + "/eliminar-abc"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(comentarioService);
    }
}