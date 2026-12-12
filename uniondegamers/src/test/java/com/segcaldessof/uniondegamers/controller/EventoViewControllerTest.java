package com.segcaldessof.uniondegamers.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.format.datetime.standard.DateTimeFormatterRegistrar;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.segcaldessof.uniondegamers.dto.ComentarioResponseDto;
import com.segcaldessof.uniondegamers.dto.EventoCrearRequestDto;
import com.segcaldessof.uniondegamers.dto.EventoModificarRequestDto;
import com.segcaldessof.uniondegamers.dto.EventoResponseDto;
import com.segcaldessof.uniondegamers.dto.RegionesResponseDto;
import com.segcaldessof.uniondegamers.enums.RegionEnum;
import com.segcaldessof.uniondegamers.security.EsAdministradorOModerador;
import com.segcaldessof.uniondegamers.service.ComentarioService;
import com.segcaldessof.uniondegamers.service.EventoService;

@ExtendWith(MockitoExtension.class)
@DisplayName("EventoViewController")
class EventoViewControllerTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2099, 6, 1, 10, 0);
    private static final LocalDateTime TERMINO = LocalDateTime.of(2099, 6, 2, 18, 0);

    private static final String INICIO_TEXTO = "2099-06-01T10:00";
    private static final String TERMINO_TEXTO = "2099-06-02T18:00";
    private static final String PASADO_TEXTO = "2000-01-01T10:00";

    private static final RegionEnum REGION = RegionEnum.values()[0];

    @Mock
    private EventoService eventoService;

    @Mock
    private ComentarioService comentarioService;

    @Mock
    private EsAdministradorOModerador esAdministradorOModerador;

    private MockMvc mockMvc;

    private final Authentication authentication =
        new UsernamePasswordAuthenticationToken("usuario123", "clave");

    @BeforeEach
    void configurar() {
        EventoViewController controller = new EventoViewController(eventoService, comentarioService, esAdministradorOModerador);

        DefaultFormattingConversionService conversion = new DefaultFormattingConversionService();
        DateTimeFormatterRegistrar iso = new DateTimeFormatterRegistrar();
        iso.setUseIsoFormat(true);
        iso.registerFormatters(conversion);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
            .setConversionService(conversion)
            .build();
    }


    private static EventoResponseDto evento(Long id) {
        return EventoResponseDto.builder()
            .id(id)
            .titulo("Torneo de prueba")
            .fechaInicioEvento(INICIO)
            .fechaTerminoEvento(TERMINO)
            .ubicacion("Calle 123")
            .region(REGION)
            .isActive(true)
            .build();
    }

    private static Page<EventoResponseDto> paginaDeEventos() {
        return new PageImpl<>(List.of(evento(1L), evento(2L)), PageRequest.of(0, 12), 2);
    }

    private static List<RegionesResponseDto> regiones() {
        return List.of(RegionesResponseDto.builder().codigo("RM").nombre("Metropolitana").build());
    }

    private MockHttpServletRequestBuilder formularioCrear(
            String titulo, String inicio, String termino, String ubicacion, String region) {
        MockHttpServletRequestBuilder peticion = post("/eventos/crear").principal(authentication);
        if (titulo != null) peticion.param("titulo", titulo);
        if (inicio != null) peticion.param("fechaInicioEvento", inicio);
        if (termino != null) peticion.param("fechaTerminoEvento", termino);
        if (ubicacion != null) peticion.param("ubicacion", ubicacion);
        if (region != null) peticion.param("region", region);
        return peticion;
    }

    private MockHttpServletRequestBuilder formularioModificar(
            String eventoId, String titulo, String inicio, String termino,
            String isActive, String ubicacion, String region) {
        MockHttpServletRequestBuilder peticion = post("/eventos/modificar");
        if (eventoId != null) peticion.param("eventoId", eventoId);
        if (titulo != null) peticion.param("titulo", titulo);
        if (inicio != null) peticion.param("fechaInicioEvento", inicio);
        if (termino != null) peticion.param("fechaTerminoEvento", termino);
        if (isActive != null) peticion.param("isActive", isActive);
        if (ubicacion != null) peticion.param("ubicacion", ubicacion);
        if (region != null) peticion.param("region", region);
        return peticion;
    }


    @Nested
    @DisplayName("Listados: GET /eventos y GET /eventos/cargar")
    class Listados {


        @ParameterizedTest(name = "GET {0} como administrador o moderador muestra TODOS los eventos")
        @CsvSource({"/eventos, eventos/lista", "/eventos/cargar, /fragments/lista-eventos"})
        void rolPrivilegiadoVeTodos(String ruta, String vista) throws Exception {
            Page<EventoResponseDto> pagina = paginaDeEventos();
            when(esAdministradorOModerador.comprobar(authentication)).thenReturn(true);
            when(eventoService.obtenerTodos(any(Pageable.class))).thenReturn(pagina);

            mockMvc.perform(get(ruta).principal(authentication))
                .andExpect(status().isOk())
                .andExpect(view().name(vista))
                .andExpect(model().attribute("eventos", pagina.getContent()))
                .andExpect(model().attribute("paginaEventos", pagina));

            verify(eventoService).obtenerTodos(any(Pageable.class));
            verify(eventoService, never()).obtenerTodosActivos(any(Pageable.class));
        }


        @ParameterizedTest(name = "GET {0} como usuario sin privilegios muestra solo eventos ACTIVOS")
        @CsvSource({"/eventos, eventos/lista", "/eventos/cargar, /fragments/lista-eventos"})
        void usuarioNormalVeSoloActivos(String ruta, String vista) throws Exception {
            Page<EventoResponseDto> pagina = paginaDeEventos();
            when(eventoService.obtenerTodosActivos(any(Pageable.class))).thenReturn(pagina);

            mockMvc.perform(get(ruta).principal(authentication))
                .andExpect(status().isOk())
                .andExpect(view().name(vista))
                .andExpect(model().attribute("eventos", pagina.getContent()))
                .andExpect(model().attribute("paginaEventos", pagina));

            verify(eventoService).obtenerTodosActivos(any(Pageable.class));
            verify(eventoService, never()).obtenerTodos(any(Pageable.class));
        }


        @ParameterizedTest(name = "GET {0} sin autenticar muestra solo eventos ACTIVOS")
        @CsvSource({"/eventos, eventos/lista", "/eventos/cargar, /fragments/lista-eventos"})
        void anonimoVeSoloActivos(String ruta, String vista) throws Exception {
            when(eventoService.obtenerTodosActivos(any(Pageable.class))).thenReturn(paginaDeEventos());

            mockMvc.perform(get(ruta))
                .andExpect(status().isOk())
                .andExpect(view().name(vista));

            verify(esAdministradorOModerador).comprobar(null);
            verify(eventoService).obtenerTodosActivos(any(Pageable.class));
            verify(eventoService, never()).obtenerTodos(any(Pageable.class));
        }


        @ParameterizedTest(name = "GET {0} sin parámetros usa página 0 y tamaño 12")
        @CsvSource({"/eventos, eventos/lista", "/eventos/cargar, /fragments/lista-eventos"})
        void usaPaginacionPorDefecto(String ruta, String vista) throws Exception {
            when(eventoService.obtenerTodosActivos(any(Pageable.class))).thenReturn(paginaDeEventos());

            mockMvc.perform(get(ruta)).andExpect(status().isOk());

            ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
            verify(eventoService).obtenerTodosActivos(captor.capture());
            assertThat(captor.getValue().getPageNumber()).isEqualTo(0);
            assertThat(captor.getValue().getPageSize()).isEqualTo(12);
        }


        @ParameterizedTest(name = "GET {0} respeta page y size enviados por el cliente")
        @CsvSource({"/eventos, eventos/lista", "/eventos/cargar, /fragments/lista-eventos"})
        void respetaPaginacionIndicada(String ruta, String vista) throws Exception {
            when(eventoService.obtenerTodosActivos(any(Pageable.class))).thenReturn(paginaDeEventos());

            mockMvc.perform(get(ruta).param("page", "2").param("size", "5"))
                .andExpect(status().isOk());

            ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
            verify(eventoService).obtenerTodosActivos(captor.capture());
            assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
            assertThat(captor.getValue().getPageSize()).isEqualTo(5);
        }
    }


    @Nested
    @DisplayName("GET /eventos/{id}")
    class Detalle {


        @Test
        @DisplayName("como administrador o moderador obtiene el evento sin filtrar por activo")
        void rolPrivilegiado() throws Exception {
            EventoResponseDto evento = evento(5L);
            Page<ComentarioResponseDto> comentarios = new PageImpl<>(List.of());
            when(esAdministradorOModerador.comprobar(authentication)).thenReturn(true);
            when(eventoService.obtenerPorId(5L)).thenReturn(evento);
            when(comentarioService.obtenerPorEventoId(any(Long.class), any(Pageable.class)))
                .thenReturn(comentarios);

            mockMvc.perform(get("/eventos/5").principal(authentication))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/detalle"))
                .andExpect(model().attribute("evento", evento))
                .andExpect(model().attribute("comentarios", comentarios));

            verify(eventoService).obtenerPorId(5L);
            verify(eventoService, never()).obtenerActivoPorId(any(Long.class));
        }


        @Test
        @DisplayName("como usuario sin privilegios solo obtiene el evento si está activo")
        void usuarioNormal() throws Exception {
            EventoResponseDto evento = evento(5L);
            Page<ComentarioResponseDto> comentarios = new PageImpl<>(List.of());
            when(eventoService.obtenerActivoPorId(5L)).thenReturn(evento);
            when(comentarioService.obtenerPorEventoId(any(Long.class), any(Pageable.class)))
                .thenReturn(comentarios);

            mockMvc.perform(get("/eventos/5").principal(authentication))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/detalle"))
                .andExpect(model().attribute("evento", evento))
                .andExpect(model().attribute("comentarios", comentarios));

            verify(eventoService).obtenerActivoPorId(5L);
            verify(eventoService, never()).obtenerPorId(any(Long.class));
        }


        @Test
        @DisplayName("pide los comentarios del evento con paginación por defecto (página 0, tamaño 12)")
        void comentariosConPaginacionPorDefecto() throws Exception {
            when(eventoService.obtenerActivoPorId(5L)).thenReturn(evento(5L));
            when(comentarioService.obtenerPorEventoId(any(Long.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

            mockMvc.perform(get("/eventos/5")).andExpect(status().isOk());

            ArgumentCaptor<Long> idCaptor = ArgumentCaptor.forClass(Long.class);
            ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
            verify(comentarioService).obtenerPorEventoId(idCaptor.capture(), pageableCaptor.capture());
            assertThat(idCaptor.getValue()).isEqualTo(5L);
            assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(0);
            assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(12);
        }


        @Test
        @DisplayName("con id no numérico responde 400 y no invoca a los servicios")
        void idNoNumerico() throws Exception {
            mockMvc.perform(get("/eventos/abc")).andExpect(status().isBadRequest());

            verifyNoInteractions(eventoService, comentarioService);
        }


        @ParameterizedTest(name = "la ruta literal {0} tiene prioridad sobre la ruta con id")
        @CsvSource({"/eventos/crear, eventos/crear", "/eventos/cargar, /fragments/lista-eventos"})
        void rutasLiteralesTienenPrioridad(String ruta, String vista) throws Exception {
            lenient().when(eventoService.obtenerTodosActivos(any(Pageable.class)))
                .thenReturn(paginaDeEventos());

            mockMvc.perform(get(ruta)).andExpect(view().name(vista));

            verify(eventoService, never()).obtenerPorId(any(Long.class));
            verify(eventoService, never()).obtenerActivoPorId(any(Long.class));
        }
    }


    @Nested
    @DisplayName("GET /eventos/crear")
    class MostrarFormularioCrear {

        @Test
        @DisplayName("muestra el formulario con un DTO vacío y la lista de regiones")
        void muestraFormulario() throws Exception {
            List<RegionesResponseDto> regiones = regiones();
            when(eventoService.obtenerRegiones()).thenReturn(regiones);

            mockMvc.perform(get("/eventos/crear"))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/crear"))
                .andExpect(model().attribute("regiones", regiones))
                .andExpect(model().attribute("evento",
                    new EventoCrearRequestDto(null, null, null, null, null)));

            verify(eventoService).obtenerRegiones();
            verifyNoMoreInteractions(eventoService);
        }
    }


    @Nested
    @DisplayName("POST /eventos/crear")
    class Crear {


        @Test
        @DisplayName("con datos válidos crea el evento con el usuario autenticado y redirige a /eventos")
        void datosValidos() throws Exception {
            mockMvc.perform(formularioCrear(
                    "Torneo de prueba", INICIO_TEXTO, TERMINO_TEXTO, "Calle 123", REGION.name()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/eventos"));

            EventoCrearRequestDto esperado =
                new EventoCrearRequestDto("Torneo de prueba", INICIO, TERMINO, "Calle 123", REGION);
            verify(eventoService).crear(esperado, authentication);
            verifyNoMoreInteractions(eventoService);
        }


        @ParameterizedTest(name = "{0}")
        @MethodSource("formulariosInvalidos")
        @DisplayName("con datos inválidos vuelve al formulario con exactamente un error en el campo esperado")
        void datosInvalidos(
                String caso, String titulo, String inicio, String termino,
                String ubicacion, String region, String campo, String codigoError) throws Exception {
            List<RegionesResponseDto> regiones = regiones();
            when(eventoService.obtenerRegiones()).thenReturn(regiones);

            mockMvc.perform(formularioCrear(titulo, inicio, termino, ubicacion, region))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/crear"))
                .andExpect(model().attributeErrorCount("evento", 1))
                .andExpect(model().attributeHasFieldErrorCode("evento", campo, codigoError))
                .andExpect(model().attribute("regiones", regiones));

            verify(eventoService, never()).crear(any(), any());
        }


        static Stream<Arguments> formulariosInvalidos() {
            String t = "Torneo de prueba";
            String u = "Calle 123";
            String r = REGION.name();
            return Stream.of(
                Arguments.of("título ausente", null, INICIO_TEXTO, TERMINO_TEXTO, u, r, "titulo", "NotBlank"),
                Arguments.of("título solo con espacios", " ".repeat(10), INICIO_TEXTO, TERMINO_TEXTO, u, r, "titulo", "NotBlank"),
                Arguments.of("título de 9 caracteres", "a".repeat(9), INICIO_TEXTO, TERMINO_TEXTO, u, r, "titulo", "Size"),
                Arguments.of("título de 151 caracteres", "a".repeat(151), INICIO_TEXTO, TERMINO_TEXTO, u, r, "titulo", "Size"),
                Arguments.of("fecha de inicio en el pasado", t, PASADO_TEXTO, TERMINO_TEXTO, u, r, "fechaInicioEvento", "FutureOrPresent"),
                Arguments.of("fecha de término en el pasado", t, INICIO_TEXTO, PASADO_TEXTO, u, r, "fechaTerminoEvento", "FutureOrPresent"),
                Arguments.of("fecha de inicio con formato inválido", t, "no-es-una-fecha", TERMINO_TEXTO, u, r, "fechaInicioEvento", "typeMismatch"),
                Arguments.of("ubicación ausente", t, INICIO_TEXTO, TERMINO_TEXTO, null, r, "ubicacion", "NotBlank"),
                Arguments.of("ubicación de 501 caracteres", t, INICIO_TEXTO, TERMINO_TEXTO, "a".repeat(501), r, "ubicacion", "Size"),
                Arguments.of("región ausente", t, INICIO_TEXTO, TERMINO_TEXTO, u, null, "region", "NotNull"),
                Arguments.of("región inexistente", t, INICIO_TEXTO, TERMINO_TEXTO, u, "REGION_QUE_NO_EXISTE", "region", "typeMismatch")
            );
        }
    }


    @Nested
    @DisplayName("GET /eventos/modificar")
    class MostrarFormularioModificar {


        @Test
        @DisplayName("carga el evento, lo convierte al DTO del formulario y agrega las regiones")
        void cargaElEvento() throws Exception {
            List<RegionesResponseDto> regiones = regiones();
            when(eventoService.obtenerPorId(5L)).thenReturn(evento(5L));
            when(eventoService.obtenerRegiones()).thenReturn(regiones);

            mockMvc.perform(get("/eventos/modificar").param("eventoId", "5"))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/modificar"))
                .andExpect(model().attribute("evento", new EventoModificarRequestDto(5L, "Torneo de prueba", INICIO, TERMINO, true, "Calle 123", REGION)))
                .andExpect(model().attribute("regiones", regiones));

            verify(eventoService).obtenerPorId(5L);
            verify(eventoService).obtenerRegiones();
            verifyNoMoreInteractions(eventoService);
        }


        @Test
        @DisplayName("sin el parámetro eventoId responde 400 y no invoca al servicio")
        void sinEventoId() throws Exception {
            mockMvc.perform(get("/eventos/modificar")).andExpect(status().isBadRequest());

            verifyNoInteractions(eventoService);
        }


        @Test
        @DisplayName("con eventoId no numérico responde 400 y no invoca al servicio")
        void eventoIdNoNumerico() throws Exception {
            mockMvc.perform(get("/eventos/modificar").param("eventoId", "abc"))
                .andExpect(status().isBadRequest());

            verifyNoInteractions(eventoService);
        }
    }


    @Nested
    @DisplayName("POST /eventos/modificar")
    class Modificar {


        @Test
        @DisplayName("con datos válidos delega el DTO al servicio y redirige a /eventos")
        void datosValidos() throws Exception {
            mockMvc.perform(formularioModificar(
                    "5", "Titulo modificado", INICIO_TEXTO, TERMINO_TEXTO, "true", "Nueva dirección 456", REGION.name()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/eventos"));

            verify(eventoService).modificar(new EventoModificarRequestDto(
                5L, "Titulo modificado", INICIO, TERMINO, true, "Nueva dirección 456", REGION));
            verifyNoMoreInteractions(eventoService);
        }


        @Test
        @DisplayName("con una región inexistente vuelve al formulario con un error y las regiones")
        void regionInexistente() throws Exception {
            List<RegionesResponseDto> regiones = regiones();
            when(eventoService.obtenerRegiones()).thenReturn(regiones);

            mockMvc.perform(formularioModificar( "5", "Titulo modificado", INICIO_TEXTO, TERMINO_TEXTO, "true", "Calle 123", "REGION_QUE_NO_EXISTE"))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/modificar"))
                .andExpect(model().attributeErrorCount("evento", 1))
                .andExpect(model().attributeHasFieldErrorCode("evento", "region", "typeMismatch"))
                .andExpect(model().attribute("regiones", regiones));

            verify(eventoService, never()).modificar(any());
        }


        @Test
        @DisplayName("con una fecha de formato inválido vuelve al formulario con un error")
        void fechaConFormatoInvalido() throws Exception {
            when(eventoService.obtenerRegiones()).thenReturn(regiones());

            mockMvc.perform(formularioModificar("5", "Titulo modificado", "no-es-una-fecha", TERMINO_TEXTO, "true", "Calle 123", REGION.name()))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/modificar"))
                .andExpect(model().attributeErrorCount("evento", 1))
                .andExpect(model().attributeHasFieldErrorCode("evento", "fechaInicioEvento", "typeMismatch"));

            verify(eventoService, never()).modificar(any());
        }
    }


    @Nested
    @DisplayName("Eliminación de eventos")
    class Eliminar {


        @Test
        @DisplayName("POST /eliminar-logico-{id} borra lógicamente y redirige a /eventos")
        void eliminarLogico() throws Exception {
            mockMvc.perform(post("/eventos/eliminar-logico-7"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/eventos"));

            verify(eventoService).borrarLogico(7L);
            verifyNoMoreInteractions(eventoService);
        }


        @Test
        @DisplayName("POST /eliminar-fisico-{id} borra físicamente y redirige a /eventos")
        void eliminarFisico() throws Exception {
            mockMvc.perform(post("/eventos/eliminar-fisico-7"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/eventos"));

            verify(eventoService).borrarFisico(7L);
            verifyNoMoreInteractions(eventoService);
        }


        @ParameterizedTest(name = "GET {0} no borra nada (error de cliente y sin invocar al servicio)")
        @CsvSource({"/eventos/eliminar-logico-7", "/eventos/eliminar-fisico-7"})
        void getNoBorraNada(String ruta) throws Exception {
            mockMvc.perform(get(ruta)).andExpect(status().is4xxClientError());

            verifyNoInteractions(eventoService);
        }


        @ParameterizedTest(name = "POST {0} con id no numérico responde 400")
        @CsvSource({"/eventos/eliminar-logico-abc", "/eventos/eliminar-fisico-abc"})
        void idNoNumerico(String ruta) throws Exception {
            mockMvc.perform(post(ruta)).andExpect(status().isBadRequest());

            verifyNoInteractions(eventoService);
        }
    }


    @Nested
    @Disabled("Pendiente de implementar en la aplicación (ver comentario de cada test)")
    @DisplayName("Reglas pendientes de implementar")
    class ReglasPendientes {


        @Test
        @DisplayName("crear sin fechas debe rechazarse (requiere @NotNull en ambas fechas del DTO)")
        void crearSinFechas() throws Exception {
            when(eventoService.obtenerRegiones()).thenReturn(regiones());

            mockMvc.perform(formularioCrear("Torneo de prueba", null, null, "Calle 123", REGION.name()))
                .andExpect(view().name("eventos/crear"))
                .andExpect(model().attributeHasFieldErrors("evento", "fechaInicioEvento", "fechaTerminoEvento"));

            verify(eventoService, never()).crear(any(), any());
        }


        @Test
        @DisplayName("crear con término anterior al inicio debe rechazarse (requiere validación de rango)")
        void crearConTerminoAnteriorAlInicio() throws Exception {
            when(eventoService.obtenerRegiones()).thenReturn(regiones());

            mockMvc.perform(formularioCrear("Torneo de prueba", TERMINO_TEXTO, INICIO_TEXTO, "Calle 123", REGION.name()))
                .andExpect(view().name("eventos/crear"))
                .andExpect(model().attributeHasErrors("evento"));

            verify(eventoService, never()).crear(any(), any());
        }


        @Test
        @DisplayName("modificar sin eventoId debe rechazarse (requiere @NotNull en el DTO)")
        void modificarSinEventoId() throws Exception {
            when(eventoService.obtenerRegiones()).thenReturn(regiones());

            mockMvc.perform(formularioModificar(null, "Titulo modificado", INICIO_TEXTO, TERMINO_TEXTO, "true", "Calle 123", REGION.name()))
                .andExpect(view().name("eventos/modificar"))
                .andExpect(model().attributeHasFieldErrors("evento", "eventoId"));

            verify(eventoService, never()).modificar(any());
        }
    }
}