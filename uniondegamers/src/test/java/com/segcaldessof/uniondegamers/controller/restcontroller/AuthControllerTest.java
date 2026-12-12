package com.segcaldessof.uniondegamers.controller.restcontroller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.segcaldessof.uniondegamers.dto.CodigoRecuperarResponseDto;
import com.segcaldessof.uniondegamers.dto.RecuperarPasswordRequestDto;
import com.segcaldessof.uniondegamers.dto.RestablecerPasswordRequestDto;
import com.segcaldessof.uniondegamers.service.AuthService;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;


    @Test
    void recuperarPassword_DatosValidos_RetornaCreated() throws Exception {

        RecuperarPasswordRequestDto request = new RecuperarPasswordRequestDto("usuario@gmail.com");

        CodigoRecuperarResponseDto response = CodigoRecuperarResponseDto
            .builder()
                .codigoString("ABC123")
            .build();

        when(authService.recuperarPassword(request)).thenReturn(response);

        mockMvc.perform(post("/auth/recuperar").contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.codigoString").value("ABC123"));

        verify(authService).recuperarPassword(request);
    }


    @Test
    void recuperarPassword_EmailVacio_RetornaBadRequest() throws Exception {

        String request = """
            {
                "email": ""
            }
            """;

        mockMvc.perform(post("/auth/recuperar").contentType(MediaType.APPLICATION_JSON)
            .content(request))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }


    @Test
    void recuperarPassword_EmailInvalido_RetornaBadRequest() throws Exception {

        String request = """
            {
                "email": "correo-invalido"
            }
            """;

        mockMvc.perform(post("/auth/recuperar").contentType(MediaType.APPLICATION_JSON)
            .content(request))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }


    @Test
    void restablecerPassword_DatosValidos_RetornaNoContent() throws Exception {

        RestablecerPasswordRequestDto request = new RestablecerPasswordRequestDto(
            "usuario@gmail.com",
            "ABC123",
            "Password123!"
        );

        mockMvc.perform(post("/auth/restablecer").contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

        verify(authService).restablecerPassword(request);
    }


    @Test
    void restablecerPassword_CodigoVacio_RetornaBadRequest() throws Exception {

        String request = """
            {
                "email": "usuario@gmail.com",
                "codigo": "",
                "nuevaPassword": "Password123!"
            }
            """;

        mockMvc.perform(post("/auth/restablecer").contentType(MediaType.APPLICATION_JSON)
            .content(request))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }


    @Test
    void restablecerPassword_PasswordNoCumpleFormato_RetornaBadRequest() throws Exception {

        String request = """
            {
                "email": "usuario@gmail.com",
                "codigo": "ABC123",
                "nuevaPassword": "password123"
            }
            """;

        mockMvc.perform(post("/auth/restablecer").contentType(MediaType.APPLICATION_JSON)
            .content(request))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }


    @Test
    void restablecerPassword_PasswordMuyCorta_RetornaBadRequest() throws Exception {

        String request = """
            {
                "email": "usuario@gmail.com",
                "codigo": "ABC123",
                "nuevaPassword": "Pass1!"
            }
            """;

        mockMvc.perform(post("/auth/restablecer").contentType(MediaType.APPLICATION_JSON)
            .content(request))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }
}