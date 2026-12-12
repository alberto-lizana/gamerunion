package com.segcaldessof.uniondegamers.controller.restcontroller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.segcaldessof.uniondegamers.dto.AsignarRolRequestDto;
import com.segcaldessof.uniondegamers.dto.UsuarioResponseDto;
import com.segcaldessof.uniondegamers.enums.RolEnum;
import com.segcaldessof.uniondegamers.service.UsuarioRolService;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(UsuarioRolController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("UsuarioRolController")
class UsuarioRolControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UsuarioRolService usuarioRolService;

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


    @Nested
    @DisplayName("DELETE /api/usuario-rol/{usuarioId}/roles")
    class QuitarTodosLosRoles {


        @Test
        @DisplayName("Debe quitar todos los roles de un usuario")
        void quitarTodosLosRoles_UsuarioExiste_RetornaNoContent() throws Exception {

            mockMvc.perform(delete("/api/usuario-rol/{usuarioId}/roles", 1L))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

            verify(usuarioRolService).quitarTodosLosRoles(1L);
        }
    }

    @Nested
    @DisplayName("DELETE /api/usuario-rol/roles/{usuarioId}/{rolId}")
    class QuitarRol {


        @Test
        @DisplayName("Debe quitar un rol específico de un usuario")
        void quitarRol_AsignacionExiste_RetornaNoContent() throws Exception {

            mockMvc.perform(delete("/api/usuario-rol/roles/{usuarioId}/{rolId}", 1L, 2L))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

            verify(usuarioRolService).quitarRol(1L, 2L);
        }
    }

    @Nested
    @DisplayName("DELETE /api/usuario-rol/roles/{rolId}/usuarios")
    class DesasignarRolDeTodosLosUsuarios {


        @Test
        @DisplayName("Debe desasignar un rol de todos los usuarios")
        void desasignarRolDeTodosLosUsuarios_RolExiste_RetornaNoContent() throws Exception {

            mockMvc.perform(delete("/api/usuario-rol/roles/{rolId}/usuarios", 2L))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

            verify(usuarioRolService).desasignarRolDeTodosLosUsuarios(2L);
        }
    }


    @Nested
    @DisplayName("POST /api/usuario-rol/asignar-rol")
    class AsignarRol {


        @Test
        @DisplayName("Debe asignar un rol y retornar el usuario actualizado")
        void asignarRol_DatosValidos_RetornaUsuarioActualizado() throws Exception {

            AsignarRolRequestDto request = new AsignarRolRequestDto(1L, RolEnum.ROLE_ADMINISTRADOR.nombreSinPrefijo());

            when(usuarioRolService.asignarRol(request))
                .thenReturn(crearUsuarioResponse());

            mockMvc.perform(post("/api/usuario-rol/asignar-rol")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("usuario123"))
                .andExpect(jsonPath("$.nombre").value("Juan"));

            verify(usuarioRolService).asignarRol(request);
        }
    }
}
