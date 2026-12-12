package com.segcaldessof.uniondegamers.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.segcaldessof.uniondegamers.dto.AsignarRolRequestDto;
import com.segcaldessof.uniondegamers.dto.UsuarioResponseDto;
import com.segcaldessof.uniondegamers.enums.RolEnum;
import com.segcaldessof.uniondegamers.exception.AsignacionYaExistenteException;
import com.segcaldessof.uniondegamers.exception.AsignacionesNoEncontradasException;
import com.segcaldessof.uniondegamers.exception.RolNoEncontradoException;
import com.segcaldessof.uniondegamers.exception.UsuarioNoEncontradoException;
import com.segcaldessof.uniondegamers.model.Rol;
import com.segcaldessof.uniondegamers.model.Usuario;
import com.segcaldessof.uniondegamers.model.UsuarioRol;
import com.segcaldessof.uniondegamers.repository.RolRepository;
import com.segcaldessof.uniondegamers.repository.UsuarioRepository;
import com.segcaldessof.uniondegamers.repository.UsuarioRolRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioRolServiceImplTest {

    @Mock
    private UsuarioRolRepository usuarioRolRepository;

    @Mock
    private RolRepository rolRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private UsuarioRolServiceImpl usuarioRolService;

    private Usuario usuario;
    private Rol rol;

    @BeforeEach
    void setUp() {
        rol = Rol
            .builder()
                .id(1L)
                .nombre(RolEnum.ROLE_ADMINISTRADOR.name())
            .build();

        usuario = Usuario
            .builder()
                .id(1L)
                .username("usuario")
                .password("password")
                .nombre("Usuario")
                .appat("Apellido")
                .email("usuario@test.com")
                .isActive(true)
                .asignacionesRoles(new ArrayList<>())
            .build();
    }


    @Test
    void quitarTodosLosRoles_ExistenAsignaciones_EliminaAsignaciones() {
        when(usuarioRolRepository.borrarAsignacionesPorUsuarioId(1L))
            .thenReturn(1);

        usuarioRolService.quitarTodosLosRoles(1L);

        verify(usuarioRolRepository).borrarAsignacionesPorUsuarioId(1L);
    }


    @Test
    void quitarTodosLosRoles_NoExistenAsignaciones_LanzaExcepcion() {
        when(usuarioRolRepository.borrarAsignacionesPorUsuarioId(1L))
            .thenReturn(0);

        assertThrows(AsignacionesNoEncontradasException.class,() -> 
            usuarioRolService.quitarTodosLosRoles(1L));

        verify(usuarioRolRepository).borrarAsignacionesPorUsuarioId(1L);
    }


    @Test
    void quitarRol_ExisteAsignacion_EliminaAsignacion() {
        when(usuarioRolRepository.borrarAsignacion(1L, 1L))
            .thenReturn(1);

        usuarioRolService.quitarRol(1L, 1L);

        verify(usuarioRolRepository).borrarAsignacion(1L, 1L);
    }


    @Test
    void quitarRol_NoExisteAsignacion_LanzaExcepcion() {
        when(usuarioRolRepository.borrarAsignacion(1L, 1L))
            .thenReturn(0);

        assertThrows(AsignacionesNoEncontradasException.class,() -> 
            usuarioRolService.quitarRol(1L, 1L));

        verify(usuarioRolRepository).borrarAsignacion(1L, 1L);
    }


    @Test
    void desasignarRolDeTodosLosUsuarios_ExistenAsignaciones_EliminaAsignaciones() {
        when(usuarioRolRepository.borrarAsignacionesPorRolId(1L))
            .thenReturn(1);

        usuarioRolService.desasignarRolDeTodosLosUsuarios(1L);

        verify(usuarioRolRepository).borrarAsignacionesPorRolId(1L);
    }


    @Test
    void desasignarRolDeTodosLosUsuarios_NoExistenAsignaciones_LanzaExcepcion() {
        when(usuarioRolRepository.borrarAsignacionesPorRolId(1L))
            .thenReturn(0);

        assertThrows(AsignacionesNoEncontradasException.class,() -> 
            usuarioRolService.desasignarRolDeTodosLosUsuarios(1L));

        verify(usuarioRolRepository).borrarAsignacionesPorRolId(1L);
    }


    @Test
    void asignarRol_UsuarioNoExiste_LanzaExcepcion() {
        AsignarRolRequestDto request = new AsignarRolRequestDto(
            1L, RolEnum.ROLE_ADMINISTRADOR.nombreSinPrefijo()
        );

        when(usuarioRepository.findByIdUsuario(1L))
            .thenReturn(Optional.empty());

        assertThrows(UsuarioNoEncontradoException.class,() -> 
            usuarioRolService.asignarRol(request));

        verify(usuarioRepository).findByIdUsuario(1L);
    }


    @Test
    void asignarRol_RolNoExiste_LanzaExcepcion() {
        AsignarRolRequestDto request = new AsignarRolRequestDto(1L, RolEnum.ROLE_ADMINISTRADOR.nombreSinPrefijo());

        when(usuarioRepository.findByIdUsuario(1L))
            .thenReturn(Optional.of(usuario));

        when(rolRepository.findRolByNombre(
            "ROLE_" + RolEnum.ROLE_ADMINISTRADOR.nombreSinPrefijo()
        )).thenReturn(Optional.empty());

        assertThrows(RolNoEncontradoException.class,() -> 
            usuarioRolService.asignarRol(request));

        verify(usuarioRepository).findByIdUsuario(1L);
        verify(rolRepository).findRolByNombre("ROLE_" + RolEnum.ROLE_ADMINISTRADOR.nombreSinPrefijo());
    }


    @Test
    void asignarRol_RolYaAsignado_LanzaExcepcion() {
        UsuarioRol asignacion = UsuarioRol
            .builder()
                .usuario(usuario)
                .rol(rol)
            .build();

        usuario.getAsignacionesRoles().add(asignacion);

        AsignarRolRequestDto request = new AsignarRolRequestDto(1L, RolEnum.ROLE_ADMINISTRADOR.nombreSinPrefijo());

        when(usuarioRepository.findByIdUsuario(1L))
            .thenReturn(Optional.of(usuario));

        when(rolRepository.findRolByNombre("ROLE_" + RolEnum.ROLE_ADMINISTRADOR.nombreSinPrefijo()))
            .thenReturn(Optional.of(rol));

        assertThrows(AsignacionYaExistenteException.class,() -> 
            usuarioRolService.asignarRol(request));

        verify(usuarioRepository).findByIdUsuario(1L);
        verify(rolRepository).findRolByNombre("ROLE_" + RolEnum.ROLE_ADMINISTRADOR.nombreSinPrefijo());
    }


    @Test
    void asignarRol_DatosCorrectos_AsignaRolYRetornaUsuario() {
        AsignarRolRequestDto request = new AsignarRolRequestDto(1L, RolEnum.ROLE_ADMINISTRADOR.nombreSinPrefijo());

        when(usuarioRepository.findByIdUsuario(1L))
            .thenReturn(Optional.of(usuario));

        when(rolRepository.findRolByNombre("ROLE_" + RolEnum.ROLE_ADMINISTRADOR.nombreSinPrefijo()))
            .thenReturn(Optional.of(rol));

        UsuarioResponseDto response = usuarioRolService.asignarRol(request);

        assertEquals(1L, response.id());
        assertEquals("usuario", response.username());
        assertEquals(1, response.asignacionesRoles().size());
        assertEquals(1L, response.asignacionesRoles().get(0).rol().idRol());

        verify(usuarioRepository).findByIdUsuario(1L);
        verify(rolRepository).findRolByNombre("ROLE_" + RolEnum.ROLE_ADMINISTRADOR.nombreSinPrefijo());
        verify(usuarioRolRepository).save(org.mockito.ArgumentMatchers.any(UsuarioRol.class));
    }
}
