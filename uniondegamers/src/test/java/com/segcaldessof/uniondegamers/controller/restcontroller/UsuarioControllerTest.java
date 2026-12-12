package com.segcaldessof.uniondegamers.controller.restcontroller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.segcaldessof.uniondegamers.dto.UsuarioRequestDto;
import com.segcaldessof.uniondegamers.dto.UsuarioResponseDto;
import com.segcaldessof.uniondegamers.service.UsuarioService;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(UsuarioController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("UsuarioController")
class UsuarioControllerTest {

    @Autowired
    private  MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UsuarioService usuarioService;

    private UsuarioResponseDto crearUsuarioResponse() {
        return UsuarioResponseDto
            .builder()
                .id(1L)
                .username("usuario123")
                .nombre("Juan")
                .appat("Perez")
                .email("juan@email.com")
                .isActive(true)
                .asignacionesRoles(List.of())
            .build();
    }

    private UsuarioRequestDto crearUsuarioRequest() {
        return new UsuarioRequestDto(
            "usuario123",
            "Password123!",
            "Juan",
            "Perez",
            "juan@email.com"
        );
    }


    @Nested
    @DisplayName("GET /api/usuario/obtener")
    class ObtenerTodos {


        @Test
        @DisplayName("Debe retornar todos los usuarios")
        void obtenerTodos_RetornaUsuarios() throws Exception {

            UsuarioResponseDto usuario = crearUsuarioResponse();

            when(usuarioService.obtenerTodos()).thenReturn(List.of(usuario));

            mockMvc.perform(get("/api/usuario/obtener"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].username").value("usuario123"))
                .andExpect(jsonPath("$[0].nombre").value("Juan"))
                .andExpect(jsonPath("$[0].email").value("juan@email.com"));

            verify(usuarioService).obtenerTodos();
        }


        @Test
        @DisplayName("Debe retornar una lista vacía cuando no hay usuarios")
        void obtenerTodos_SinUsuarios_RetornaListaVacia() throws Exception {

            when(usuarioService.obtenerTodos()).thenReturn(List.of());

            mockMvc.perform(get("/api/usuario/obtener"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

            verify(usuarioService).obtenerTodos();
        }
    }


    @Nested
    @DisplayName("GET /api/usuario/perfil")
    class ObtenerPerfil {


        @Test
        @DisplayName("Debe retornar el perfil del usuario autenticado")
        void obtenerPerfil_UsuarioAutenticado_RetornaPerfil() throws Exception {

            Authentication authentication = org.mockito.Mockito.mock(Authentication.class);

            when(authentication.getName()).thenReturn("usuario123");
            when(usuarioService.obtenerPerfil("usuario123"))
                .thenReturn(crearUsuarioResponse());

            mockMvc.perform(get("/api/usuario/perfil")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("usuario123"))
                .andExpect(jsonPath("$.nombre").value("Juan"));

            verify(usuarioService).obtenerPerfil("usuario123");
        }
    }


    @Nested
    @DisplayName("GET /api/usuario/obtener/{id}")
    class ObtenerPorId {


        @Test
        @DisplayName("Debe retornar el usuario correspondiente al ID")
        void obtenerPorId_UsuarioExiste_RetornaUsuario() throws Exception {

            when(usuarioService.obtenerPorId(1L))
                .thenReturn(crearUsuarioResponse());

            mockMvc.perform(get("/api/usuario/obtener/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("usuario123"))
                .andExpect(jsonPath("$.email").value("juan@email.com"));

            verify(usuarioService).obtenerPorId(1L);
        }
    }


    @Nested
    @DisplayName("POST /api/usuario/crear")
    class Crear {

        
        @Test
        @DisplayName("Debe crear un usuario con datos válidos")
        void crear_DatosValidos_RetornaUsuarioCreado() throws Exception {

            UsuarioRequestDto request = crearUsuarioRequest();

            when(usuarioService.crear(request))
                .thenReturn(crearUsuarioResponse());

            mockMvc.perform(post("/api/usuario/crear")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("usuario123"))
                .andExpect(jsonPath("$.nombre").value("Juan"));

            verify(usuarioService).crear(request);
        }


        @Test
        @DisplayName("No debe crear un usuario con username vacío")
        void crear_UsernameVacio_RetornaBadRequest() throws Exception {

            UsuarioRequestDto request = new UsuarioRequestDto(
                "",
                "Password123!",
                "Juan",
                "Perez",
                "juan@email.com"
            );

            mockMvc.perform(post("/api/usuario/crear")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

            verifyNoInteractions(usuarioService);
        }


        @Test
        @DisplayName("No debe crear un usuario con contraseña inválida")
        void crear_PasswordInvalida_RetornaBadRequest() throws Exception {

            UsuarioRequestDto request = new UsuarioRequestDto(
                "usuario123",
                "password123",
                "Juan",
                "Perez",
                "juan@email.com"
            );

            mockMvc.perform(post("/api/usuario/crear")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

            verifyNoInteractions(usuarioService);
        }


        @Test
        @DisplayName("No debe crear un usuario con email inválido")
        void crear_EmailInvalido_RetornaBadRequest() throws Exception {

            UsuarioRequestDto request = new UsuarioRequestDto(
                "usuario123",
                "Password123!",
                "Juan",
                "Perez",
                "correo-invalido"
            );

            mockMvc.perform(post("/api/usuario/crear")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

            verifyNoInteractions(usuarioService);
        }
    }


    @Nested
    @DisplayName("PATCH /api/usuario/borrar-logico/{id}")
    class BorrarLogico {


        @Test
        @DisplayName("Debe realizar el borrado lógico del usuario")
        void borrarLogico_UsuarioExiste_RetornaNoContent() throws Exception {

            mockMvc.perform(patch("/api/usuario/borrar-logico/{id}", 1L))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

            verify(usuarioService).borrarLogico(1L);
        }
    }


    @Nested
    @DisplayName("DELETE /api/usuario/borrar/{id}")
    class BorrarFisico {


        @Test
        @DisplayName("Debe eliminar físicamente el usuario")
        void borrarFisico_UsuarioExiste_RetornaNoContent() throws Exception {

            mockMvc.perform(delete("/api/usuario/borrar/{id}", 1L))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

            verify(usuarioService).borrarPorId(1L);
        }
    }
}
