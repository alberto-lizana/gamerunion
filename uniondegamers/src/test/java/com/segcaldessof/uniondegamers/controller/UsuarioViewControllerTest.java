package com.segcaldessof.uniondegamers.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.segcaldessof.uniondegamers.dto.UsuarioRequestDto;
import com.segcaldessof.uniondegamers.dto.UsuarioResponseDto;
import com.segcaldessof.uniondegamers.service.UsuarioService;

class UsuarioViewControllerTest {

    private static final String USERNAME = "usuario123";
    private static final String PASSWORD = "Password123!";
    private static final String NOMBRE = "Juan";
    private static final String APPAT = "Pérez";
    private static final String EMAIL = "juan@correo.com";

    private UsuarioService usuarioService;
    private MockMvc mockMvc;

    private final Authentication authentication = new UsernamePasswordAuthenticationToken("usuario123", "clave");

    @BeforeEach
    void configurar() {
        usuarioService = mock(UsuarioService.class);
        mockMvc = MockMvcBuilders
            .standaloneSetup(new UsuarioViewController(usuarioService))
            .build();
    }


    private UsuarioResponseDto usuario(Long id, String username) {
        return UsuarioResponseDto
            .builder()
                .id(id)
                .username(username)
                .nombre(NOMBRE)
                .appat(APPAT)
                .email(EMAIL)
                .isActive(true)
            .build();
    }

    private MockHttpServletRequestBuilder postCrear(
            String username, String password, String nombre, String appat, String email) {
        MockHttpServletRequestBuilder peticion = post("/usuarios/crear");
        if (username != null) peticion.param("username", username);
        if (password != null) peticion.param("password", password);
        if (nombre != null) peticion.param("nombre", nombre);
        if (appat != null) peticion.param("appat", appat);
        if (email != null) peticion.param("email", email);
        return peticion;
    }


    private void esperarErrorEnFormulario(
            MockHttpServletRequestBuilder peticion, String campo, String codigoError) throws Exception {

        mockMvc.perform(peticion)
            .andExpect(status().isOk())
            .andExpect(view().name("usuarios/crear"))
            .andExpect(model().attributeErrorCount("usuario", 1))
            .andExpect(model().attributeHasFieldErrorCode("usuario", campo, codigoError));

        verify(usuarioService, never()).crear(any());
    }


    @Test
    void obtenerTodos_RetornaLaVistaListaConLosUsuarios() throws Exception {

        List<UsuarioResponseDto> usuarios = List.of(usuario(1L, "ana"), usuario(2L, "luis"));
        when(usuarioService.obtenerTodos()).thenReturn(usuarios);

        mockMvc.perform(get("/usuarios/obtener"))
            .andExpect(status().isOk())
            .andExpect(view().name("usuarios/lista"))
            .andExpect(model().attribute("usuarios", usuarios));

        verify(usuarioService).obtenerTodos();
        verifyNoMoreInteractions(usuarioService);
    }


    @Test
    void obtenerPorId_IdValido_RetornaLaVistaDetalleConElUsuario() throws Exception {

        UsuarioResponseDto usuario = usuario(5L, "ana");
        when(usuarioService.obtenerPorId(5L)).thenReturn(usuario);

        mockMvc.perform(get("/usuarios/obtener/5"))
            .andExpect(status().isOk())
            .andExpect(view().name("usuarios/detalle"))
            .andExpect(model().attribute("usuario", usuario));

        verify(usuarioService).obtenerPorId(5L);
        verifyNoMoreInteractions(usuarioService);
    }


    @Test
    void obtenerPorId_IdNoNumerico_RetornaBadRequest() throws Exception {

        mockMvc.perform(get("/usuarios/obtener/abc"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(usuarioService);
    }


    @Test
    void obtenerPerfil_UsaElNombreDelUsuarioAutenticado() throws Exception {

        UsuarioResponseDto perfil = usuario(1L, "usuario123");
        when(usuarioService.obtenerPerfil("usuario123")).thenReturn(perfil);

        mockMvc.perform(get("/usuarios/perfil").principal(authentication))
            .andExpect(status().isOk())
            .andExpect(view().name("usuarios/perfil"))
            .andExpect(model().attribute("usuario", perfil));

        verify(usuarioService).obtenerPerfil("usuario123");
        verifyNoMoreInteractions(usuarioService);
    }


    @Test
    void mostrarFormulario_RetornaLaVistaCrearConUnDtoVacio() throws Exception {

        mockMvc.perform(get("/usuarios/crear"))
            .andExpect(status().isOk())
            .andExpect(view().name("usuarios/crear"))
            .andExpect(model().attribute("usuario",
                new UsuarioRequestDto(null, null, null, null, null)));

        verifyNoInteractions(usuarioService);
    }


    @Test
    void crear_DatosValidos_CreaElUsuarioYRedirigeAlLogin() throws Exception {

        mockMvc.perform(postCrear(USERNAME, PASSWORD, NOMBRE, APPAT, EMAIL))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login"));

        verify(usuarioService).crear(new UsuarioRequestDto(USERNAME, PASSWORD, NOMBRE, APPAT, EMAIL));
        verifyNoMoreInteractions(usuarioService);
    }


    @Test
    void crear_UsernameAusente_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(null, PASSWORD, NOMBRE, APPAT, EMAIL), "username", "NotBlank");
    }


    @Test
    void crear_UsernameSoloEspacios_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear("   ", PASSWORD, NOMBRE, APPAT, EMAIL), "username", "NotBlank");
    }


    @Test
    void crear_UsernameDeDosCaracteres_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear("ab", PASSWORD, NOMBRE, APPAT, EMAIL), "username", "Size");
    }


    @Test
    void crear_UsernameDeCincuentaYUnCaracteres_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear("a".repeat(51), PASSWORD, NOMBRE, APPAT, EMAIL), "username", "Size");
    }


    @Test
    void crear_PasswordAusente_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(USERNAME, null, NOMBRE, APPAT, EMAIL), "password", "NotBlank");
    }


    @Test
    void crear_PasswordDeNueveCaracteres_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(USERNAME, "Abcdefg!h", NOMBRE, APPAT, EMAIL), "password", "Size");
    }


    @Test
    void crear_PasswordDeCincuentaYUnCaracteres_VuelveAlFormularioConError() throws Exception {
        String larga = "Aa!" + "a".repeat(48);
        esperarErrorEnFormulario(postCrear(USERNAME, larga, NOMBRE, APPAT, EMAIL), "password", "Size");
    }


    @Test
    void crear_PasswordSinMayuscula_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(USERNAME, "password123!", NOMBRE, APPAT, EMAIL), "password", "Pattern");
    }


    @Test
    void crear_PasswordSinMinuscula_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(USERNAME, "PASSWORD123!", NOMBRE, APPAT, EMAIL), "password", "Pattern");
    }


    @Test
    void crear_PasswordSinCaracterEspecial_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(USERNAME, "Password1234", NOMBRE, APPAT, EMAIL), "password", "Pattern");
    }


    @Test
    void crear_PasswordConEspacioAlInicio_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(USERNAME, " Password123!", NOMBRE, APPAT, EMAIL), "password", "Pattern");
    }


    @Test
    void crear_NombreAusente_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(USERNAME, PASSWORD, null, APPAT, EMAIL), "nombre", "NotBlank");
    }


    @Test
    void crear_NombreDeDosCaracteres_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(USERNAME, PASSWORD, "Al", APPAT, EMAIL), "nombre", "Size");
    }


    @Test
    void crear_ApellidoAusente_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(USERNAME, PASSWORD, NOMBRE, null, EMAIL), "appat", "NotBlank");
    }


    @Test
    void crear_ApellidoDeDosCaracteres_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(USERNAME, PASSWORD, NOMBRE, "Li", EMAIL), "appat", "Size");
    }


    @Test
    void crear_EmailAusente_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(USERNAME, PASSWORD, NOMBRE, APPAT, null), "email", "NotBlank");
    }


    @Test
    void crear_EmailInvalido_VuelveAlFormularioConError() throws Exception {
        esperarErrorEnFormulario(postCrear(USERNAME, PASSWORD, NOMBRE, APPAT, "no-es-un-email"), "email", "Email");
    }


    @Test
    void borrarLogico_RedirigeALaListaYDelegaElId() throws Exception {

        mockMvc.perform(post("/usuarios/borrar-logico/7"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/usuarios/obtener"));

        verify(usuarioService).borrarLogico(7L);
        verifyNoMoreInteractions(usuarioService);
    }


    @Test
    void borrarLogico_IdNoNumerico_RetornaBadRequest() throws Exception {

        mockMvc.perform(post("/usuarios/borrar-logico/abc"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(usuarioService);
    }


    @Test
    void borrarLogico_ConGet_NoBorraNada() throws Exception {

        mockMvc.perform(get("/usuarios/borrar-logico/7"))
            .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(usuarioService);
    }


    @Test
    void borrarFisico_RedirigeALaListaYDelegaElId() throws Exception {

        mockMvc.perform(post("/usuarios/borrar/7"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/usuarios/obtener"));

        verify(usuarioService).borrarPorId(7L);
        verifyNoMoreInteractions(usuarioService);
    }


    @Test
    void borrarFisico_IdNoNumerico_RetornaBadRequest() throws Exception {

        mockMvc.perform(post("/usuarios/borrar/abc"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(usuarioService);
    }


    @Test
    void borrarFisico_ConGet_NoBorraNada() throws Exception {

        mockMvc.perform(get("/usuarios/borrar/7"))
            .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(usuarioService);
    }
}