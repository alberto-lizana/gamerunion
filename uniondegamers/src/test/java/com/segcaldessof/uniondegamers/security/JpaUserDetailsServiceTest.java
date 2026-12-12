package com.segcaldessof.uniondegamers.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.segcaldessof.uniondegamers.enums.RolEnum;
import com.segcaldessof.uniondegamers.model.Rol;
import com.segcaldessof.uniondegamers.model.Usuario;
import com.segcaldessof.uniondegamers.model.UsuarioRol;
import com.segcaldessof.uniondegamers.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("JpaUserDetailsService")
class JpaUserDetailsServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private JpaUserDetailsService jpaUserDetailsService;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        Rol rolAdministrador = Rol
            .builder()
                .id(1L)
                .nombre(RolEnum.ROLE_ADMINISTRADOR.name())
            .build();

        Rol rolUsuario = Rol
            .builder()
                .id(2L)
                .nombre(RolEnum.ROLE_USUARIO.name())
            .build();

        UsuarioRol asignacionAdministrador = UsuarioRol
            .builder()
                .id(1L)
                .rol(rolAdministrador)
            .build();

        UsuarioRol asignacionUsuario = UsuarioRol
            .builder()
                .id(2L)
                .rol(rolUsuario)
            .build();

        usuario = Usuario
            .builder()
                .id(1L)
                .username("testuser")
                .password("passwordEncriptada")
                .nombre("Usuario")
                .appat("Prueba")
                .email("test@test.com")
                .isActive(true)
                .asignacionesRoles(List.of(
                    asignacionAdministrador,
                    asignacionUsuario
                ))
            .build();
    }


    @Nested
    @DisplayName("Cargar usuario por username")
    class CargarUsuario {


        @Test
        @DisplayName("Encuentra al usuario y devuelve sus datos correctamente")
        void loadUserByUsername_UsuarioExistente_RetornaUserDetails() {

            when(usuarioRepository.findByUsername("testuser"))
                .thenReturn(Optional.of(usuario));

            UserDetails resultado = jpaUserDetailsService.loadUserByUsername("testuser");

            assertEquals("testuser", resultado.getUsername());
            assertEquals("passwordEncriptada", resultado.getPassword());
            assertTrue(resultado.isEnabled());
        }


        @Test
        @DisplayName("Convierte correctamente los roles del usuario en autoridades")
        void loadUserByUsername_UsuarioConRoles_RetornaAutoridades() {

            when(usuarioRepository.findByUsername("testuser"))
                .thenReturn(Optional.of(usuario));

            UserDetails resultado = jpaUserDetailsService.loadUserByUsername("testuser");

            List<String> autoridades = resultado.getAuthorities()
                .stream()
                .map(authority -> authority.getAuthority())
                .toList();

            assertEquals(2, autoridades.size());
            assertTrue(autoridades.contains(RolEnum.ROLE_ADMINISTRADOR.name()));
            assertTrue(autoridades.contains(RolEnum.ROLE_USUARIO.name()));
        }

        @Test
        @DisplayName("No encuentra al usuario y lanza UsernameNotFoundException")
        void loadUserByUsername_UsuarioInexistente_LanzaExcepcion() {

            when(usuarioRepository.findByUsername("inexistente"))
                .thenReturn(Optional.empty());

            assertThrows(UsernameNotFoundException.class, () -> 
                jpaUserDetailsService.loadUserByUsername("inexistente"));
        }

        @Test
        @DisplayName("Devuelve un usuario deshabilitado cuando su cuenta está inactiva")
        void loadUserByUsername_UsuarioInactivo_RetornaDeshabilitado() {

            usuario.setIsActive(false);

            when(usuarioRepository.findByUsername("testuser"))
                .thenReturn(Optional.of(usuario));

            UserDetails resultado =
                jpaUserDetailsService.loadUserByUsername("testuser");

            assertFalse(resultado.isEnabled());
        }
    }
}
