package com.segcaldessof.uniondegamers.controller.restcontroller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.segcaldessof.uniondegamers.dto.RolNombreRequestDto;
import com.segcaldessof.uniondegamers.dto.RolResponseDto;
import com.segcaldessof.uniondegamers.service.RolService;

import tools.jackson.databind.ObjectMapper;


@WebMvcTest(RolController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("RolController")
class RolControllerTest {

    private static final String BASE = "/api/rol";

    private static final String MSG_ID_OBLIGATORIO = "idRol: El id es obligatorio";
    private static final String MSG_NOMBRE_VACIO = "nombre: El nombre no puede estar vacío";
    private static final String MSG_NOMBRE_TAMANIO =
        "nombre: El nombre del rol debe tener entre 3 y 50 caracteres";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RolService rolService;

    private static RolResponseDto rol(Long id, String nombre) {
        return RolResponseDto.builder().idRol(id).nombre(nombre).build();
    }

    private ResultActions patchModificar(Object body) throws Exception {
        return mockMvc.perform(patch(BASE + "/modificar-nombre")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(body)));
    }

    private void esperarErrorDeValidacion(ResultActions resultado, String path, String... errores)
            throws Exception {
        resultado
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.mensaje").value("Error de validación"))
            .andExpect(jsonPath("$.path").value(path))
            .andExpect(jsonPath("$.timestamp").exists())
            .andExpect(jsonPath("$.errores", containsInAnyOrder(errores)));
    }

    private void esperarPeticionInvalida(ResultActions resultado, String path) throws Exception {
        resultado
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.mensaje").value("Petición inválida"))
            .andExpect(jsonPath("$.path").value(path))
            .andExpect(jsonPath("$.errores", hasSize(1)));
    }


    @Nested
    @DisplayName("GET /todos")
    class ObtenerTodos {

        @Test
        @DisplayName("responde 200 con la lista de roles en el orden entregado por el servicio")
        void retornaLista() throws Exception {
            when(rolService.obtenerTodos()).thenReturn(List.of(
                rol(1L, "ROLE_ADMINISTRADOR"),
                rol(2L, "ROLE_MODERADOR"),
                rol(3L, "ROLE_USUARIO")));

            mockMvc.perform(get(BASE + "/todos"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].idRol").value(1))
                .andExpect(jsonPath("$[0].nombre").value("ROLE_ADMINISTRADOR"))
                .andExpect(jsonPath("$[1].nombre").value("ROLE_MODERADOR"))
                .andExpect(jsonPath("$[2].nombre").value("ROLE_USUARIO"));

            verify(rolService).obtenerTodos();
            verifyNoMoreInteractions(rolService);
        }


        @Test
        @DisplayName("responde 200 con un arreglo vacío si no hay roles")
        void retornaListaVacia() throws Exception {
            when(rolService.obtenerTodos()).thenReturn(List.of());

            mockMvc.perform(get(BASE + "/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
        }


        @Test
        @DisplayName("la ruta literal /todos no se confunde con /{id}")
        void noSeInterpretaComoId() throws Exception {
            when(rolService.obtenerTodos()).thenReturn(List.of());

            mockMvc.perform(get(BASE + "/todos")).andExpect(status().isOk());

            verify(rolService, never()).obtenerPorId(any(Long.class));
        }
    }


    @Nested
    @DisplayName("GET /{id}")
    class ObtenerPorId {

        @Test
        @DisplayName("responde 200 con el rol y delega el id al servicio")
        void retornaRol() throws Exception {
            when(rolService.obtenerPorId(2L)).thenReturn(rol(2L, "ROLE_MODERADOR"));

            mockMvc.perform(get(BASE + "/2"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.idRol").value(2))
                .andExpect(jsonPath("$.nombre").value("ROLE_MODERADOR"));

            verify(rolService).obtenerPorId(2L);
            verifyNoMoreInteractions(rolService);
        }


        @Test
        @DisplayName("no serializa los campos nulos (@JsonInclude NON_NULL)")
        void omiteCamposNulos() throws Exception {
            when(rolService.obtenerPorId(2L)).thenReturn(rol(2L, null));

            mockMvc.perform(get(BASE + "/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idRol").value(2))
                .andExpect(jsonPath("$.nombre").doesNotExist());
        }


        @Test
        @DisplayName("responde 400 si el id no es numérico y no invoca al servicio")
        void idNoNumerico() throws Exception {
            esperarPeticionInvalida(mockMvc.perform(get(BASE + "/abc")), BASE + "/abc");

            verifyNoInteractions(rolService);
        }
    }


    @Nested
    @DisplayName("PATCH /modificar-nombre")
    class ModificarNombre {


        @Test
        @DisplayName("con datos válidos responde 200 y delega el DTO tal cual al servicio")
        void datosValidos() throws Exception {
            RolNombreRequestDto request = new RolNombreRequestDto(2L, "ROLE_SUPERVISOR");
            when(rolService.modificarNombre(request)).thenReturn(rol(2L, "ROLE_SUPERVISOR"));

            patchModificar(request)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.idRol").value(2))
                .andExpect(jsonPath("$.nombre").value("ROLE_SUPERVISOR"));

            verify(rolService).modificarNombre(request);
            verifyNoMoreInteractions(rolService);
        }

        @ParameterizedTest(name = "nombre de {0} caracteres (límite válido)")
        @ValueSource(ints = {3, 50})
        void nombreEnLosLimitesPermitidos(int longitud) throws Exception {
            String nombre = "a".repeat(longitud);
            RolNombreRequestDto request = new RolNombreRequestDto(2L, nombre);
            when(rolService.modificarNombre(request)).thenReturn(rol(2L, nombre));

            patchModificar(request).andExpect(status().isOk());

            verify(rolService).modificarNombre(request);
        }


        @Test
        @DisplayName("idRol = 1 (mínimo permitido) es válido")
        void idRolMinimoPermitido() throws Exception {
            RolNombreRequestDto request = new RolNombreRequestDto(1L, "ROLE_ADMIN");
            when(rolService.modificarNombre(request)).thenReturn(rol(1L, "ROLE_ADMIN"));

            patchModificar(request).andExpect(status().isOk());

            verify(rolService).modificarNombre(request);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("solicitudesInvalidas")
        @DisplayName("con datos inválidos responde 400 con el mensaje exacto y no invoca al servicio")
        void datosInvalidos(String caso, RolNombreRequestDto request, String[] erroresEsperados)
                throws Exception {
            esperarErrorDeValidacion(patchModificar(request), BASE + "/modificar-nombre", erroresEsperados);

            verifyNoInteractions(rolService);
        }

        static Stream<Arguments> solicitudesInvalidas() {
            return Stream.of(
                Arguments.of("idRol nulo",
                    new RolNombreRequestDto(null, "ROLE_ADMIN"),
                    new String[] {MSG_ID_OBLIGATORIO}),
                Arguments.of("nombre nulo",
                    new RolNombreRequestDto(2L, null),
                    new String[] {MSG_NOMBRE_VACIO}),
                Arguments.of("nombre vacío (rompe tamaño y no-vacío)",
                    new RolNombreRequestDto(2L, ""),
                    new String[] {MSG_NOMBRE_VACIO, MSG_NOMBRE_TAMANIO}),
                Arguments.of("nombre solo con espacios (3)",
                    new RolNombreRequestDto(2L, "   "),
                    new String[] {MSG_NOMBRE_VACIO}),
                Arguments.of("nombre de 2 caracteres",
                    new RolNombreRequestDto(2L, "ab"),
                    new String[] {MSG_NOMBRE_TAMANIO}),
                Arguments.of("nombre de 51 caracteres",
                    new RolNombreRequestDto(2L, "a".repeat(51)),
                    new String[] {MSG_NOMBRE_TAMANIO})
            );
        }

        @ParameterizedTest(name = "idRol = {0}")
        @ValueSource(longs = {0L, -1L})
        @DisplayName("con idRol menor a 1 responde 400 solo por el campo idRol")
        void idRolMenorAUno(long idRol) throws Exception {
            patchModificar(new RolNombreRequestDto(idRol, "ROLE_ADMIN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensaje").value("Error de validación"))
                .andExpect(jsonPath("$.errores", hasSize(1)))
                .andExpect(jsonPath("$.errores", hasItem(startsWith("idRol: "))));

            verifyNoInteractions(rolService);
        }


        @Test
        @DisplayName("con un JSON mal formado responde 400 (petición inválida)")
        void jsonMalFormado() throws Exception {
            esperarPeticionInvalida(
                mockMvc.perform(patch(BASE + "/modificar-nombre")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{ \"idRol\": ")),
                BASE + "/modificar-nombre");

            verifyNoInteractions(rolService);
        }


        @Test
        @DisplayName("con idRol no numérico responde 400 (petición inválida)")
        void idRolConTipoIncorrecto() throws Exception {
            esperarPeticionInvalida(
                mockMvc.perform(patch(BASE + "/modificar-nombre")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{ \"idRol\": \"abc\", \"nombre\": \"ROLE_ADMIN\" }")),
                BASE + "/modificar-nombre");

            verifyNoInteractions(rolService);
        }


        @Test
        @DisplayName("sin cuerpo responde 400 (petición inválida)")
        void sinCuerpo() throws Exception {
            esperarPeticionInvalida(
                mockMvc.perform(patch(BASE + "/modificar-nombre").contentType(MediaType.APPLICATION_JSON)),
                BASE + "/modificar-nombre");

            verifyNoInteractions(rolService);
        }
    }


    @Nested
    @DisplayName("DELETE /borrar/{id}")
    class Eliminar {


        @Test
        @DisplayName("responde 204 sin cuerpo y delega el id al servicio")
        void idValido() throws Exception {
            mockMvc.perform(delete(BASE + "/borrar/3"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

            verify(rolService).eliminar(3L);
            verifyNoMoreInteractions(rolService);
        }


        @Test
        @DisplayName("responde 400 si el id no es numérico y no invoca al servicio")
        void idNoNumerico() throws Exception {
            esperarPeticionInvalida(
                mockMvc.perform(delete(BASE + "/borrar/abc")), BASE + "/borrar/abc");

            verifyNoInteractions(rolService);
        }
    }


    @Nested
    @DisplayName("Errores propagados por el servicio")
    class ErroresDelServicio {


        @Test
        @DisplayName("IllegalStateException al eliminar responde 409 con el cuerpo de error estándar")
        void eliminarConConflicto() throws Exception {
            doThrow(new IllegalStateException("El rol está asignado a usuarios"))
                .when(rolService).eliminar(1L);

            mockMvc.perform(delete(BASE + "/borrar/1"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.mensaje").value("Operación no permitida"))
                .andExpect(jsonPath("$.errores", containsInAnyOrder("El rol está asignado a usuarios")))
                .andExpect(jsonPath("$.path").value(BASE + "/borrar/1"));
        }


        @Test
        @DisplayName("IllegalStateException al modificar responde 409 con el cuerpo de error estándar")
        void modificarConConflicto() throws Exception {
            RolNombreRequestDto request = new RolNombreRequestDto(2L, "ROLE_ADMIN");
            when(rolService.modificarNombre(request))
                .thenThrow(new IllegalStateException("Ya existe un rol con ese nombre"));

            patchModificar(request)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.mensaje").value("Operación no permitida"))
                .andExpect(jsonPath("$.errores", containsInAnyOrder("Ya existe un rol con ese nombre")));
        }


        @Test
        @DisplayName("un error inesperado responde 500 genérico y NO expone el detalle interno")
        void errorInesperadoNoExponeDetalles() throws Exception {
            doThrow(new RuntimeException("detalle interno: fallo en la tabla roles"))
                .when(rolService).eliminar(1L);

            mockMvc.perform(delete(BASE + "/borrar/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.mensaje").value("Error interno del servidor"))
                .andExpect(jsonPath("$.errores", containsInAnyOrder("Ocurrió un error inesperado.")))
                .andExpect(content().string(not(containsString("detalle interno"))));
        }
    }


    @Nested
    @Disabled("Pendiente de implementar en la aplicación (ver comentario de cada test)")
    @DisplayName("Reglas pendientes de implementar")
    class ReglasPendientes {


        @Test
        @DisplayName("modificar con Content-Type no soportado debe responder 415 (requiere handler en GlobalExceptionHandler)")
        void contentTypeNoSoportado() throws Exception {
            mockMvc.perform(patch(BASE + "/modificar-nombre")
                    .contentType(MediaType.TEXT_PLAIN)
                    .content("texto"))
                .andExpect(status().isUnsupportedMediaType());

            verifyNoInteractions(rolService);
        }

        
        @Test
        @DisplayName("usar PUT en /modificar-nombre debe responder 405 (requiere handler en GlobalExceptionHandler)")
        void metodoNoPermitido() throws Exception {
            mockMvc.perform(put(BASE + "/modificar-nombre")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"))
                .andExpect(status().isMethodNotAllowed());

            verifyNoInteractions(rolService);
        }
    }
}