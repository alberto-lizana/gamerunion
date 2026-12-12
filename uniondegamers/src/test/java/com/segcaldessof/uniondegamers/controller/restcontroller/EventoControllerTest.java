package com.segcaldessof.uniondegamers.controller.restcontroller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import com.segcaldessof.uniondegamers.dto.ComentarioResponseDto;
import com.segcaldessof.uniondegamers.dto.EventoCrearRequestDto;
import com.segcaldessof.uniondegamers.dto.EventoModificarRequestDto;
import com.segcaldessof.uniondegamers.dto.EventoResponseDto;
import com.segcaldessof.uniondegamers.enums.RegionEnum;
import com.segcaldessof.uniondegamers.service.EventoService;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(EventoController.class)
@AutoConfigureMockMvc(addFilters = false)
class EventoControllerTest {

    private static final String BASE = "/api/evento";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EventoService eventoService;

    private final Authentication authentication = new UsernamePasswordAuthenticationToken("usuario123", "clave");

    private final RegionEnum region = RegionEnum.values()[0];

    private final LocalDateTime inicio = LocalDateTime.now().plusDays(10).withNano(0);
    private final LocalDateTime termino = inicio.plusDays(1);

    private EventoResponseDto evento(Long id, String titulo) {
        return EventoResponseDto
            .builder()
                .id(id)
                .titulo(titulo)
                .ubicacion("Calle 123")
                .region(region)
                .isActive(true)
                .fechaInicioEvento(inicio)
                .fechaTerminoEvento(termino)
                .fechaCreacion(LocalDateTime.of(2026, 1, 15, 10, 30))
            .build();
    }

    private EventoCrearRequestDto crearDto(
            String titulo, LocalDateTime fechaInicio, LocalDateTime fechaTermino,
            String ubicacion, RegionEnum regionEvento) {
        return new EventoCrearRequestDto(titulo, fechaInicio, fechaTermino, ubicacion, regionEvento);
    }

    private EventoCrearRequestDto crearDtoValido() {
        return crearDto("Torneo de prueba", inicio, termino, "Calle 123", region);
    }

    private void postCrearYEsperarBadRequest(EventoCrearRequestDto dto) throws Exception {
        mockMvc.perform(post(BASE + "/crear")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(eventoService);
    }


    @Test
    void obtenerRegiones_RetornaOkConLaListaDelServicio() throws Exception {

        when(eventoService.obtenerRegiones()).thenReturn(List.of());

        mockMvc.perform(get(BASE + "/obtener-regiones"))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        verify(eventoService).obtenerRegiones();
    }


    @Test
    void obtenerTodos_RetornaOkConPaginaDeEventos() throws Exception {

        Page<EventoResponseDto> pagina = new PageImpl<>(
            List.of(evento(1L, "Primer evento"), evento(2L, "Segundo evento")),
            PageRequest.of(0, 12),
            2
        );

        when(eventoService.obtenerTodos(any(Pageable.class))).thenReturn(pagina);

        mockMvc.perform(get(BASE + "/obtener-todos"))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.content.length()").value(2))
            .andExpect(jsonPath("$.content[0].id").value(1))
            .andExpect(jsonPath("$.content[0].titulo").value("Primer evento"))
            .andExpect(jsonPath("$.content[1].id").value(2))
            .andExpect(jsonPath("$.totalElements").value(2));
    }


    @Test
    void obtenerTodos_SinParametros_UsaPaginacionPorDefecto() throws Exception {

        when(eventoService.obtenerTodos(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get(BASE + "/obtener-todos"))
            .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(eventoService).obtenerTodos(captor.capture());

        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(0);
        assertThat(pageable.getPageSize()).isEqualTo(12);
        assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "fechaCreacion"));
    }


    @Test
    void obtenerTodos_ConParametros_UsaLaPaginacionIndicada() throws Exception {

        when(eventoService.obtenerTodos(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get(BASE + "/obtener-todos")
                .param("page", "3")
                .param("size", "6")
                .param("sort", "titulo,asc"))
            .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(eventoService).obtenerTodos(captor.capture());

        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(3);
        assertThat(pageable.getPageSize()).isEqualTo(6);
        assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "titulo"));
    }


    @Test
    void obtenerTodos_SinEventos_RetornaPaginaVacia() throws Exception {

        when(eventoService.obtenerTodos(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 12), 0));

        mockMvc.perform(get(BASE + "/obtener-todos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isEmpty())
            .andExpect(jsonPath("$.totalElements").value(0));
    }


    @Test
    void obtenerTodosActivos_RetornaOkConPaginaDeEventos() throws Exception {

        Page<EventoResponseDto> pagina = new PageImpl<>(
            List.of(evento(1L, "Evento activo")),
            PageRequest.of(0, 12),
            1
        );

        when(eventoService.obtenerTodosActivos(any(Pageable.class))).thenReturn(pagina);

        mockMvc.perform(get(BASE + "/obtener-todos-activos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].titulo").value("Evento activo"))
            .andExpect(jsonPath("$.content[0].isActive").value(true));

        verify(eventoService).obtenerTodosActivos(any(Pageable.class));
        verify(eventoService, never()).obtenerTodos(any(Pageable.class));
    }


    @Test
    void obtenerTodosActivos_SinParametros_UsaPaginacionPorDefecto() throws Exception {

        when(eventoService.obtenerTodosActivos(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get(BASE + "/obtener-todos-activos"))
            .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(eventoService).obtenerTodosActivos(captor.capture());

        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(0);
        assertThat(pageable.getPageSize()).isEqualTo(12);
        assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "fechaCreacion"));
    }


    @Test
    void obtenerTodosActivos_ConParametros_UsaLaPaginacionIndicada() throws Exception {

        when(eventoService.obtenerTodosActivos(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get(BASE + "/obtener-todos-activos")
                .param("page", "1")
                .param("size", "4"))
            .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(eventoService).obtenerTodosActivos(captor.capture());

        assertThat(captor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(captor.getValue().getPageSize()).isEqualTo(4);
    }


    @Test
    void obtenerPorId_IdValido_RetornaOkConElEvento() throws Exception {

        EventoResponseDto respuesta = EventoResponseDto.builder()
            .id(1L)
            .titulo("Torneo de prueba")
            .isActive(true)
            .comentarios(List.of(
                ComentarioResponseDto.builder().id(9L).contenido("Buen evento").build()
            ))
            .build();

        when(eventoService.obtenerPorId(1L)).thenReturn(respuesta);

        mockMvc.perform(get(BASE + "/obtener-1"))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.titulo").value("Torneo de prueba"))
            .andExpect(jsonPath("$.comentarios.length()").value(1))
            .andExpect(jsonPath("$.comentarios[0].contenido").value("Buen evento"))
            .andExpect(jsonPath("$.autorEvento").doesNotExist())
            .andExpect(jsonPath("$.ubicacion").doesNotExist());

        verify(eventoService).obtenerPorId(1L);
    }


    @Test
    void obtenerPorId_IdNoNumerico_RetornaBadRequest() throws Exception {

        mockMvc.perform(get(BASE + "/obtener-abc"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(eventoService);
    }

    
    @Test
    void obtenerActivoPorId_IdValido_RetornaOkConElEvento() throws Exception {

        when(eventoService.obtenerActivoPorId(3L)).thenReturn(evento(3L, "Evento activo"));

        mockMvc.perform(get(BASE + "/obtener-activos-3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(3))
            .andExpect(jsonPath("$.titulo").value("Evento activo"))
            .andExpect(jsonPath("$.isActive").value(true));

        verify(eventoService).obtenerActivoPorId(3L);
    }


    @Test
    void obtenerActivoPorId_IdNoNumerico_RetornaBadRequest() throws Exception {

        mockMvc.perform(get(BASE + "/obtener-activos-abc"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(eventoService);
    }


    @Test
    void crear_DatosValidos_RetornaCreated() throws Exception {

        EventoCrearRequestDto request = crearDtoValido();

        when(eventoService.crear(request, authentication))
            .thenReturn(evento(10L, "Torneo de prueba"));

        mockMvc.perform(post(BASE + "/crear")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.titulo").value("Torneo de prueba"));

        verify(eventoService).crear(request, authentication);
    }


    @Test
    void crear_TituloDeDiezCaracteres_RetornaCreated() throws Exception {

        EventoCrearRequestDto request = crearDto("a".repeat(10), inicio, termino, "Calle 123", region);

        when(eventoService.crear(request, authentication)).thenReturn(evento(10L, "a".repeat(10)));

        mockMvc.perform(post(BASE + "/crear")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated());
    }

    
    @Test
    void crear_TituloDeCientoCincuentaCaracteres_RetornaCreated() throws Exception {

        EventoCrearRequestDto request = crearDto("a".repeat(150), inicio, termino, "Calle 123", region);

        when(eventoService.crear(request, authentication)).thenReturn(evento(10L, "a".repeat(150)));

        mockMvc.perform(post(BASE + "/crear")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated());
    }


    @Test
    void crear_TituloNulo_RetornaBadRequest() throws Exception {
        postCrearYEsperarBadRequest(crearDto(null, inicio, termino, "Calle 123", region));
    }


    @Test
    void crear_TituloVacio_RetornaBadRequest() throws Exception {
        postCrearYEsperarBadRequest(crearDto("", inicio, termino, "Calle 123", region));
    }


    @Test
    void crear_TituloMuyCorto_RetornaBadRequest() throws Exception {
        postCrearYEsperarBadRequest(crearDto("Corto", inicio, termino, "Calle 123", region));
    }


    @Test
    void crear_TituloMuyLargo_RetornaBadRequest() throws Exception {
        postCrearYEsperarBadRequest(crearDto("a".repeat(151), inicio, termino, "Calle 123", region));
    }


    @Test
    void crear_FechaInicioEnElPasado_RetornaBadRequest() throws Exception {
        postCrearYEsperarBadRequest(
            crearDto("Torneo de prueba", LocalDateTime.now().minusDays(1), termino, "Calle 123", region));
    }


    @Test
    void crear_FechaTerminoEnElPasado_RetornaBadRequest() throws Exception {
        postCrearYEsperarBadRequest(
            crearDto("Torneo de prueba", inicio, LocalDateTime.now().minusDays(1), "Calle 123", region));
    }


    @Test
    void crear_UbicacionVacia_RetornaBadRequest() throws Exception {
        postCrearYEsperarBadRequest(crearDto("Torneo de prueba", inicio, termino, "", region));
    }


    @Test
    void crear_UbicacionNula_RetornaBadRequest() throws Exception {
        postCrearYEsperarBadRequest(crearDto("Torneo de prueba", inicio, termino, null, region));
    }


    @Test
    void crear_UbicacionMuyLarga_RetornaBadRequest() throws Exception {
        postCrearYEsperarBadRequest(
            crearDto("Torneo de prueba", inicio, termino, "a".repeat(501), region));
    }


    @Test
    void crear_RegionNula_RetornaBadRequest() throws Exception {
        postCrearYEsperarBadRequest(crearDto("Torneo de prueba", inicio, termino, "Calle 123", null));
    }


    @Test
    void crear_RegionInexistente_RetornaBadRequest() throws Exception {

        String request = """
            {
                "titulo": "Torneo de prueba",
                "fechaInicioEvento": "2099-01-01T10:00:00",
                "fechaTerminoEvento": "2099-01-02T10:00:00",
                "ubicacion": "Calle 123",
                "region": "REGION_QUE_NO_EXISTE"
            }
            """;

        mockMvc.perform(post(BASE + "/crear")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(eventoService);
    }


    @Test
    void crear_FechasNulas_RetornaCreated_ComportamientoActual() throws Exception {

        EventoCrearRequestDto request = crearDto("Torneo de prueba", null, null, "Calle 123", region);

        when(eventoService.crear(request, authentication))
            .thenReturn(evento(10L, "Torneo de prueba"));

        mockMvc.perform(post(BASE + "/crear")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated());
    }


    @Test
    void crear_SinCuerpo_RetornaBadRequest() throws Exception {

        mockMvc.perform(post(BASE + "/crear")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(eventoService);
    }


    @Test
    void modificar_DatosValidos_RetornaOk() throws Exception {

        EventoModificarRequestDto request = new EventoModificarRequestDto(
            10L, "Titulo modificado", inicio, termino, true, "Nueva dirección 456", region
        );

        when(eventoService.modificar(request)).thenReturn(evento(10L, "Titulo modificado"));

        mockMvc.perform(put(BASE + "/modificar")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.titulo").value("Titulo modificado"));

        verify(eventoService).modificar(request);
    }


    @Test
    void modificar_SinCuerpo_RetornaBadRequest() throws Exception {

        mockMvc.perform(put(BASE + "/modificar")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(eventoService);
    }


    @Test
    void modificar_RegionInexistente_RetornaBadRequest() throws Exception {

        String request = """
            {
                "eventoId": 10,
                "region": "REGION_QUE_NO_EXISTE"
            }
            """;

        mockMvc.perform(put(BASE + "/modificar")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(eventoService);
    }


    @Test
    void borrarLogico_IdValido_RetornaNoContent() throws Exception {

        mockMvc.perform(patch(BASE + "/borrar-logico-1"))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

        verify(eventoService).borrarLogico(1L);
    }


    @Test
    void borrarLogico_IdNoNumerico_RetornaBadRequest() throws Exception {

        mockMvc.perform(patch(BASE + "/borrar-logico-abc"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(eventoService);
    }


    @Test
    void borrarFisico_IdValido_RetornaNoContent() throws Exception {

        mockMvc.perform(delete(BASE + "/borrar-fisico-1"))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

        verify(eventoService).borrarFisico(1L);
    }


    @Test
    void borrarFisico_IdNoNumerico_RetornaBadRequest() throws Exception {

        mockMvc.perform(delete(BASE + "/borrar-fisico-abc"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(eventoService);
    }
}