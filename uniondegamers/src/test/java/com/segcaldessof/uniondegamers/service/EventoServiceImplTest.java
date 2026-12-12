package com.segcaldessof.uniondegamers.service;

import static com.segcaldessof.uniondegamers.enums.RegionEnum.METROPOLITANA;
import static com.segcaldessof.uniondegamers.enums.RegionEnum.VALPARAÍSO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;

import com.segcaldessof.uniondegamers.dto.EventoCrearRequestDto;
import com.segcaldessof.uniondegamers.dto.EventoModificarRequestDto;
import com.segcaldessof.uniondegamers.dto.EventoResponseDto;
import com.segcaldessof.uniondegamers.enums.RegionEnum;
import com.segcaldessof.uniondegamers.exception.EventoNoEncontradoException;
import com.segcaldessof.uniondegamers.exception.UsuarioNoEncontradoException;
import com.segcaldessof.uniondegamers.model.Evento;
import com.segcaldessof.uniondegamers.model.Usuario;
import com.segcaldessof.uniondegamers.repository.ComentarioRepository;
import com.segcaldessof.uniondegamers.repository.EventoRepository;
import com.segcaldessof.uniondegamers.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class EventoServiceImplTest {

    @Mock
    private EventoRepository eventoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ComentarioRepository comentarioRepository;

    @InjectMocks
    private EventoServiceImpl eventoService;

    private Usuario usuario;
    private Evento evento;

    private final LocalDateTime fechaInicio = LocalDateTime.of(2027, 5, 10, 18, 0);

    private final LocalDateTime fechaTermino = LocalDateTime.of(2027, 5, 10, 22, 0);

    @BeforeEach
    void setUp() {
        usuario = crearUsuario(null);

        evento = Evento
            .builder()
                .id(1L)
                .titulo("Evento de prueba")
                .autor(usuario)
                .fechaInicioEvento(fechaInicio)
                .fechaTerminoEvento(fechaTermino)
                .ubicacion("Santiago")
                .region(METROPOLITANA)
                .isActive(true)
            .build();
    }

    private Usuario crearUsuario(List<Evento> eventos) {
        return Usuario
            .builder()
                .id(1L)
                .username("usuario")
                .nombre("Nombre")
                .appat("Apellido")
                .email("usuario@test.com")
                .isActive(true)
                .asignacionesRoles(new ArrayList<>())
                .eventosEscritos(eventos)
            .build();
    }


    @Test
    void obtenerRegiones_RetornaTodasLasRegiones() {

        var response = eventoService.obtenerRegiones();

        assertEquals(RegionEnum.values().length, response.size());
        assertEquals(RegionEnum.LIBERTADOR_BERNARDO_O1HIGGINS.name(),response.get(7).codigo());
        assertEquals("LIBERTADOR BERNARDO O'HIGGINS",response.get(7).nombre());
    }


    @Test
    void obtenerTodos_RetornaEventos() {

        var pageable = PageRequest.of(0, 10);
        Page<Evento> pagina = new PageImpl<>(List.of(evento));

        when(eventoRepository.obtenerTodos(pageable))
            .thenReturn(pagina);

        Page<EventoResponseDto> response = eventoService.obtenerTodos(pageable);

        assertEquals(1, response.getTotalElements());
        assertEquals("Evento de prueba", response.getContent().get(0).titulo());
    }


    @Test
    void obtenerTodosActivos_RetornaEventosActivos() {

        var pageable = PageRequest.of(0, 10);
        Page<Evento> pagina = new PageImpl<>(List.of(evento));

        when(eventoRepository.obtenerTodosActivos(pageable))
            .thenReturn(pagina);

        Page<EventoResponseDto> response = eventoService.obtenerTodosActivos(pageable);

        assertEquals(1, response.getTotalElements());
        assertEquals(true, response.getContent().get(0).isActive());
    }


    @Test
    void obtenerPorId_EventoExiste_RetornaEvento() {

        when(eventoRepository.obtenerPorId(1L))
            .thenReturn(Optional.of(evento));

        EventoResponseDto response = eventoService.obtenerPorId(1L);

        assertEquals(evento.getId(), response.id());
        assertEquals(evento.getTitulo(), response.titulo());
    }

    @Test
    void obtenerPorId_EventoNoExiste_LanzaExcepcion() {

        when(eventoRepository.obtenerPorId(1L))
            .thenReturn(Optional.empty());

        assertThrows(EventoNoEncontradoException.class,() -> 
            eventoService.obtenerPorId(1L));
    }


    @Test
    void obtenerActivoPorId_EventoExiste_RetornaEvento() {

        when(eventoRepository.obtenerActivoPorId(1L))
            .thenReturn(Optional.of(evento));

        EventoResponseDto response = eventoService.obtenerActivoPorId(1L);

        assertEquals(evento.getId(), response.id());
        assertTrue(response.isActive());
    }

    @Test
    void obtenerActivoPorId_EventoNoExiste_LanzaExcepcion() {

        when(eventoRepository.obtenerActivoPorId(1L))
            .thenReturn(Optional.empty());

        assertThrows(EventoNoEncontradoException.class,() -> 
            eventoService.obtenerActivoPorId(1L));
    }


    @Test
    void crear_UsuarioExisteConEventosNull_CreaEvento() {

        Authentication authentication = org.mockito.Mockito.mock(Authentication.class);

        when(authentication.getName()).thenReturn("usuario");
        when(usuarioRepository.findByUsername("usuario"))
            .thenReturn(Optional.of(usuario));

        EventoCrearRequestDto dto = new EventoCrearRequestDto(
            "Nuevo evento de prueba",
            fechaInicio,
            fechaTermino,
            "Santiago",
            METROPOLITANA
        );

        EventoResponseDto response = eventoService.crear(dto, authentication);

        assertEquals(dto.titulo(), response.titulo());
        assertEquals(dto.region(), response.region());
        assertNotNull(usuario.getEventosEscritos());
        assertEquals(1, usuario.getEventosEscritos().size());

        verify(eventoRepository).save(any(Evento.class));
    }


    @Test
    void crear_UsuarioExisteConEventosInicializados_AgregaEvento() {

        List<Evento> eventosExistentes = new ArrayList<>();
        eventosExistentes.add(evento);

        usuario.setEventosEscritos(eventosExistentes);

        Authentication authentication = org.mockito.Mockito.mock(Authentication.class);

        when(authentication.getName()).thenReturn("usuario");
        when(usuarioRepository.findByUsername("usuario"))
            .thenReturn(Optional.of(usuario));

        EventoCrearRequestDto dto = new EventoCrearRequestDto(
            "Nuevo evento de prueba",
            fechaInicio,
            fechaTermino,
            "Santiago",
            METROPOLITANA
        );

        eventoService.crear(dto, authentication);

        assertEquals(2, usuario.getEventosEscritos().size());
        assertTrue(usuario.getEventosEscritos().contains(evento));

        verify(eventoRepository).save(any(Evento.class));
    }


    @Test
    void crear_UsuarioNoExiste_LanzaExcepcion() {

        Authentication authentication = org.mockito.Mockito.mock(Authentication.class);

        when(authentication.getName()).thenReturn("usuario");
        when(usuarioRepository.findByUsername("usuario"))
            .thenReturn(Optional.empty());

        EventoCrearRequestDto dto = new EventoCrearRequestDto(
            "Nuevo evento de prueba",
            fechaInicio,
            fechaTermino,
            "Santiago",
            METROPOLITANA
        );

        assertThrows(UsuarioNoEncontradoException.class,() -> 
            eventoService.crear(dto, authentication));
    }


    @Test
    void modificar_EventoExisteActualizaTodosLosCampos() {

        when(eventoRepository.obtenerPorId(1L))
            .thenReturn(Optional.of(evento));

        LocalDateTime nuevaFechaInicio = fechaInicio.plusDays(1);
        LocalDateTime nuevaFechaTermino = fechaTermino.plusDays(1);

        EventoModificarRequestDto dto = new EventoModificarRequestDto(
            1L,
            "Titulo modificado",
            nuevaFechaInicio,
            nuevaFechaTermino,
            false,
            "Valparaíso",
            VALPARAÍSO
        );

        EventoResponseDto response = eventoService.modificar(dto);

        assertEquals("Titulo modificado", response.titulo());
        assertEquals(nuevaFechaInicio, response.fechaInicioEvento());
        assertEquals(nuevaFechaTermino, response.fechaTerminoEvento());
        assertFalse(response.isActive());
        assertEquals("Valparaíso", response.ubicacion());
        assertEquals(VALPARAÍSO, response.region());
    }

    
    @Test
    void modificar_EventoExisteSinCambios_MantieneValores() {

        when(eventoRepository.obtenerPorId(1L))
            .thenReturn(Optional.of(evento));

        EventoModificarRequestDto dto = new EventoModificarRequestDto(
            1L,
            evento.getTitulo(),
            evento.getFechaInicioEvento(),
            evento.getFechaTerminoEvento(),
            evento.isActive(),
            evento.getUbicacion(),
            evento.getRegion()
        );

        EventoResponseDto response = eventoService.modificar(dto);

        assertEquals(evento.getTitulo(), response.titulo());
        assertEquals(evento.getFechaInicioEvento(), response.fechaInicioEvento());
        assertEquals(evento.getFechaTerminoEvento(), response.fechaTerminoEvento());
        assertEquals(evento.isActive(), response.isActive());
        assertEquals(evento.getUbicacion(), response.ubicacion());
        assertEquals(evento.getRegion(), response.region());
    }


    @Test
    void modificar_EventoNoExiste_LanzaExcepcion() {

        when(eventoRepository.obtenerPorId(1L))
            .thenReturn(Optional.empty());

        EventoModificarRequestDto dto = new EventoModificarRequestDto(
            1L,
            "Titulo modificado",
            fechaInicio,
            fechaTermino,
            false,
            "Valparaíso",
            VALPARAÍSO
        );

        assertThrows(EventoNoEncontradoException.class, () -> 
            eventoService.modificar(dto));
    }


    @Test
    void borrarLogico_EventoExiste_DesactivaEvento() {

        when(eventoRepository.obtenerPorId(1L))
            .thenReturn(Optional.of(evento));

        eventoService.borrarLogico(1L);

        assertFalse(evento.isActive());
    }


    @Test
    void borrarLogico_EventoNoExiste_LanzaExcepcion() {

        when(eventoRepository.obtenerPorId(1L))
            .thenReturn(Optional.empty());

        assertThrows(EventoNoEncontradoException.class, () -> 
            eventoService.borrarLogico(1L));
    }


    @Test
    void borrarFisico_EventoExiste_EliminaEvento() {

        List<Evento> eventos = new ArrayList<>();
        eventos.add(evento);

        usuario.setEventosEscritos(eventos);

        when(eventoRepository.obtenerPorId(1L))
            .thenReturn(Optional.of(evento));

        eventoService.borrarFisico(1L);

        assertFalse(usuario.getEventosEscritos().contains(evento));

        verify(eventoRepository).delete(evento);
    }


    @Test
    void borrarFisico_EventoNoExiste_LanzaExcepcion() {

        when(eventoRepository.obtenerPorId(1L))
            .thenReturn(Optional.empty());

        assertThrows(EventoNoEncontradoException.class, () -> 
            eventoService.borrarFisico(1L));
    }
}
