package com.segcaldessof.uniondegamers.security;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.segcaldessof.uniondegamers.config.AdminProperties;
import com.segcaldessof.uniondegamers.enums.RolEnum;
import com.segcaldessof.uniondegamers.model.Rol;
import com.segcaldessof.uniondegamers.model.Usuario;
import com.segcaldessof.uniondegamers.model.UsuarioRol;
import com.segcaldessof.uniondegamers.repository.EventoRepository;
import com.segcaldessof.uniondegamers.repository.RolRepository;
import com.segcaldessof.uniondegamers.repository.UsuarioRepository;
import com.segcaldessof.uniondegamers.repository.UsuarioRolRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas de AdminInitializer")
class AdminInitializerTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RolRepository rolRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UsuarioRolRepository usuarioRolRepository;

    @Mock
    private EventoRepository eventoRepository;

    @Mock
    private ApplicationArguments applicationArguments;

    private AdminProperties adminProperties;

    private AdminInitializer adminInitializer;

    private Rol rolAdministrador;
    private Rol rolModerador;

    @BeforeEach
    void setUp() {
        adminProperties = new AdminProperties(
            "admin",
            "password123",
            "Administrador",
            "Inicial",
            "admin@test.com"
        );

        adminInitializer = new AdminInitializer(
            usuarioRepository,
            adminProperties,
            passwordEncoder,
            rolRepository,
            usuarioRolRepository,
            eventoRepository
        );

        rolAdministrador = Rol
            .builder()
                .nombre(RolEnum.ROLE_ADMINISTRADOR.name())
            .build();

        rolModerador = Rol
            .builder()
                .nombre(RolEnum.ROLE_MODERADOR.name())
            .build();
    }

    private void configurarRoles() {
        when(rolRepository.obtenerTodosLosRoles())
            .thenReturn(List.of(rolAdministrador, rolModerador));
    }


    @Nested
    @DisplayName("Validación de roles")
    class ValidacionRoles {


        @Test
        @DisplayName("Lanza excepción cuando no existe el rol administrador")
        void run_SinRolAdministrador_LanzaExcepcion() {

            when(rolRepository.obtenerTodosLosRoles())
                .thenReturn(List.of(rolModerador));

            assertThrows(IllegalStateException.class, () -> 
                adminInitializer.run(applicationArguments));

            verify(usuarioRepository, never()).existsByEmail(any());
        }


        @Test
        @DisplayName("Lanza excepción cuando no existe el rol moderador")
        void run_SinRolModerador_LanzaExcepcion() {

            when(rolRepository.obtenerTodosLosRoles())
                .thenReturn(List.of(rolAdministrador));

            assertThrows(IllegalStateException.class, () -> 
                adminInitializer.run(applicationArguments));

            verify(usuarioRepository, never()).existsByEmail(any());
        }
    }


    @Nested
    @DisplayName("Creación del administrador")
    class CreacionAdministrador {


        @Test
        @DisplayName("No crea administrador cuando ya existe")
        void run_AdminYaExiste_NoCreaOtro() {

            configurarRoles();

            when(usuarioRepository.existsByEmail(adminProperties.email()))
                .thenReturn(true);

            adminInitializer.run(applicationArguments);

            verify(usuarioRepository, never()).save(any(Usuario.class));
            verify(passwordEncoder, never()).encode(any());
            verify(usuarioRolRepository, never()).save(any(UsuarioRol.class));
            verify(eventoRepository, never()).count();
            verify(eventoRepository, never()).saveAll(anyList());
        }


        @Test
        @DisplayName("Crea administrador con contraseña codificada")
        void run_AdminNoExiste_CreaAdministrador() {

            configurarRoles();

            when(usuarioRepository.existsByEmail(adminProperties.email()))
                .thenReturn(false);

            when(passwordEncoder.encode(adminProperties.password()))
                .thenReturn("password-codificada");

            when(eventoRepository.count()).thenReturn(1L);

            adminInitializer.run(applicationArguments);

            verify(passwordEncoder).encode(adminProperties.password());

            verify(usuarioRepository).save(argThat(usuario ->
                usuario.getUsername().equals(adminProperties.username()) &&
                usuario.getPassword().equals("password-codificada") &&
                usuario.getNombre().equals(adminProperties.nombre()) &&
                usuario.getAppat().equals(adminProperties.appat()) &&
                usuario.getEmail().equals(adminProperties.email()) &&
                Boolean.TRUE.equals(usuario.getIsActive())
            ));
        }


        @Test
        @DisplayName("Guarda las asignaciones de administrador y moderador")
        void run_AdminNoExiste_GuardaDosRoles() {

            configurarRoles();

            when(usuarioRepository.existsByEmail(adminProperties.email()))
                .thenReturn(false);

            when(passwordEncoder.encode(adminProperties.password()))
                .thenReturn("password-codificada");

            when(eventoRepository.count()).thenReturn(1L);

            adminInitializer.run(applicationArguments);

            verify(usuarioRolRepository, times(2))
                .save(any(UsuarioRol.class));

            verify(usuarioRolRepository).save(argThat(asignacion ->
                asignacion.getRol().getNombre()
                    .equals(RolEnum.ROLE_ADMINISTRADOR.name())
            ));

            verify(usuarioRolRepository).save(argThat(asignacion ->
                asignacion.getRol().getNombre()
                    .equals(RolEnum.ROLE_MODERADOR.name())
            ));
        }
    }


    @Nested
    @DisplayName("Creación de eventos iniciales")
    class CreacionEventos {


        @Test
        @DisplayName("Crea los 25 eventos cuando no existen eventos")
        void run_SinEventos_CreaEventosIniciales() {

            configurarRoles();

            when(usuarioRepository.existsByEmail(adminProperties.email()))
                .thenReturn(false);

            when(passwordEncoder.encode(adminProperties.password()))
                .thenReturn("password-codificada");

            when(eventoRepository.count()).thenReturn(0L);

            adminInitializer.run(applicationArguments);

            verify(eventoRepository).saveAll(argThat(eventos ->
                ((List<?>) eventos).size() == 25));
        }


        @Test
        @DisplayName("No crea eventos cuando ya existen")
        void run_ConEventos_NoCreaEventosIniciales() {

            configurarRoles();

            when(usuarioRepository.existsByEmail(adminProperties.email()))
                .thenReturn(false);

            when(passwordEncoder.encode(adminProperties.password()))
                .thenReturn("password-codificada");

            when(eventoRepository.count()).thenReturn(5L);

            adminInitializer.run(applicationArguments);

            verify(eventoRepository, never()).saveAll(anyList());
        }
    }
}
