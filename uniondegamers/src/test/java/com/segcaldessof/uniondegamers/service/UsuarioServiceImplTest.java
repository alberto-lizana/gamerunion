package com.segcaldessof.uniondegamers.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.segcaldessof.uniondegamers.dto.UsuarioRequestDto;
import com.segcaldessof.uniondegamers.dto.UsuarioResponseDto;
import com.segcaldessof.uniondegamers.enums.RolEnum;
import com.segcaldessof.uniondegamers.exception.CredencialesExistentesException;
import com.segcaldessof.uniondegamers.exception.RolNoEncontradoException;
import com.segcaldessof.uniondegamers.exception.UsuarioNoEncontradoException;
import com.segcaldessof.uniondegamers.model.Rol;
import com.segcaldessof.uniondegamers.model.Usuario;
import com.segcaldessof.uniondegamers.model.UsuarioRol;
import com.segcaldessof.uniondegamers.repository.RolRepository;
import com.segcaldessof.uniondegamers.repository.UsuarioRepository;
import com.segcaldessof.uniondegamers.repository.UsuarioRolRepository;
import com.segcaldessof.uniondegamers.security.PasswordConfig;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RolRepository rolRepository;

    @Mock
    private UsuarioRolRepository usuarioRolRepository;

    @Mock
    private PasswordConfig passwordConfig;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioServiceImpl usuarioService;

    private Usuario usuario;
    private Rol rolUsuario;

    @BeforeEach
    void setUp() {

        rolUsuario = Rol
            .builder()
                .id(1L)
                .nombre(RolEnum.ROLE_USUARIO.name())
            .build();

        usuario = crearUsuario(1L, "usuario");
    }

    private Usuario crearUsuario(Long id, String username) {
        return Usuario
            .builder()
                .id(id)
                .username(username)
                .password("Password123!")
                .nombre("Nombre")
                .appat("Apellido")
                .email(username + "@test.com")
                .isActive(true)
                .asignacionesRoles(new ArrayList<>())
            .build();
    }

    private UsuarioRequestDto crearRequest() {
        return new UsuarioRequestDto(
            "nuevoUsuario",
            "Password123!",
            "NombreNuevo",
            "ApellidoNuevo",
            "nuevo@test.com"
        );
    }


    @Test
    void obtenerTodos_RetornaUsuarios() {

        when(usuarioRepository.findAllConRoles())
            .thenReturn(List.of(usuario));

        List<UsuarioResponseDto> response = usuarioService.obtenerTodos();

        assertEquals(1, response.size());
        assertEquals(usuario.getId(), response.get(0).id());
        assertEquals(usuario.getUsername(), response.get(0).username());
    }

    @Test
    void obtenerTodos_NoExistenUsuarios_RetornaListaVacia() {

        when(usuarioRepository.findAllConRoles())
            .thenReturn(List.of());

        List<UsuarioResponseDto> response = usuarioService.obtenerTodos();

        assertTrue(response.isEmpty());
    }


    @Test
    void obtenerPorId_UsuarioExiste_RetornaUsuario() {

        when(usuarioRepository.findByIdUsuario(1L))
            .thenReturn(Optional.of(usuario));

        UsuarioResponseDto response = usuarioService.obtenerPorId(1L);

        assertEquals(usuario.getId(), response.id());
        assertEquals(usuario.getUsername(), response.username());
    }

    @Test
    void obtenerPorId_UsuarioNoExiste_LanzaExcepcion() {

        when(usuarioRepository.findByIdUsuario(1L))
            .thenReturn(Optional.empty());

        assertThrows(UsuarioNoEncontradoException.class, () -> 
            usuarioService.obtenerPorId(1L));
    }


    @Test
    void crear_CredencialesExistentes_LanzaExcepcion() {

        UsuarioRequestDto dto = crearRequest();

        when(usuarioRepository.existenCredenciales(dto.username(), dto.email()))
            .thenReturn(true);

        assertThrows(CredencialesExistentesException.class, () ->
            usuarioService.crear(dto));
    }


    @Test
    void crear_RolPorDefectoNoExiste_LanzaExcepcion() {

        UsuarioRequestDto dto = crearRequest();

        when(usuarioRepository.existenCredenciales(dto.username(), dto.email()))
            .thenReturn(false);

        when(rolRepository.findRolByNombre(RolEnum.ROLE_USUARIO.name()))
            .thenReturn(Optional.empty());

        assertThrows(RolNoEncontradoException.class, () -> 
            usuarioService.crear(dto));
    }

    @Test
    void crear_DatosValidos_CreaUsuarioYAsignaRol() {

        UsuarioRequestDto dto = crearRequest();

        when(usuarioRepository.existenCredenciales(dto.username(), dto.email()))
            .thenReturn(false);

        when(rolRepository.findRolByNombre(RolEnum.ROLE_USUARIO.name()))
            .thenReturn(Optional.of(rolUsuario));

        when(passwordConfig.passwordEncoder())
            .thenReturn(passwordEncoder);

        when(passwordEncoder.encode(dto.password()))
            .thenReturn("passwordCodificada");

        when(usuarioRepository.save(any(Usuario.class)))
            .thenAnswer(invocation -> {
                Usuario nuevo = invocation.getArgument(0);
                nuevo.setId(2L);
                nuevo.setIsActive(true);
                return nuevo;
            });

        UsuarioResponseDto response = usuarioService.crear(dto);

        assertEquals(2L, response.id());
        assertEquals(dto.username(), response.username());
        assertEquals(dto.nombre(), response.nombre());
        assertEquals(dto.appat(), response.appat());
        assertEquals(dto.email(), response.email());

        assertEquals(1, response.asignacionesRoles().size());
        assertEquals(RolEnum.ROLE_USUARIO.name(), response.asignacionesRoles().get(0).rol().nombre());

        verify(passwordEncoder).encode(dto.password());
        verify(usuarioRepository).save(any(Usuario.class));
        verify(usuarioRolRepository).save(any(UsuarioRol.class));
    }


    @Test
    void borrarLogico_UsuarioExiste_DesactivaUsuario() {

        when(usuarioRepository.findByIdUsuario(1L))
            .thenReturn(Optional.of(usuario));

        UsuarioResponseDto response =
            usuarioService.borrarLogico(1L);

        assertFalse(usuario.getIsActive());
        assertFalse(response.isActive());
    }

    @Test
    void borrarLogico_UsuarioNoExiste_LanzaExcepcion() {

        when(usuarioRepository.findByIdUsuario(1L))
            .thenReturn(Optional.empty());

        assertThrows(UsuarioNoEncontradoException.class, () -> 
            usuarioService.borrarLogico(1L));
    }


    @Test
    void borrarPorId_UsuarioExiste_EliminaUsuario() {

        when(usuarioRepository.deleteByIdUsuario(1L))
            .thenReturn(1);

        usuarioService.borrarPorId(1L);

        verify(usuarioRepository).deleteByIdUsuario(1L);
    }

    @Test
    void borrarPorId_UsuarioNoExiste_LanzaExcepcion() {

        when(usuarioRepository.deleteByIdUsuario(1L))
            .thenReturn(0);

        assertThrows(UsuarioNoEncontradoException.class, () -> 
            usuarioService.borrarPorId(1L));
    }


    @Test
    void obtenerPerfil_UsuarioExiste_RetornaPerfil() {

        when(usuarioRepository.findByUsername("usuario"))
            .thenReturn(Optional.of(usuario));

        UsuarioResponseDto response = usuarioService.obtenerPerfil("usuario");

        assertEquals(usuario.getId(), response.id());
        assertEquals(usuario.getUsername(), response.username());
        assertEquals(usuario.getEmail(), response.email());
    }

    @Test
    void obtenerPerfil_UsuarioNoExiste_LanzaExcepcion() {

        when(usuarioRepository.findByUsername("usuario"))
            .thenReturn(Optional.empty());

        assertThrows(UsuarioNoEncontradoException.class, () -> 
            usuarioService.obtenerPerfil("usuario"));
    }
}
