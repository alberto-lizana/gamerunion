package com.segcaldessof.uniondegamers.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.List;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import tools.jackson.core.exc.StreamReadException;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import tools.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

@ExtendWith(MockitoExtension.class)
@DisplayName("JwtAuthenticationFilter")
class JwtAuthenticationFilterTest {

    @Mock
    private AuthenticationManager authenticationManager;

    private ObjectMapper objectMapper;
    private ValidatorFactory validatorFactory;
    private Validator validator;

    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();

        jwtAuthenticationFilter = new JwtAuthenticationFilter(
            authenticationManager,
            objectMapper,
            validator
        );
    }

    @AfterEach
    void tearDown() {
        validatorFactory.close();
    }


    @Nested
    @DisplayName("Intentar autenticación")
    class IntentarAutenticacion {


        @Test
        @DisplayName("Autentica correctamente cuando las credenciales son válidas")
        void attemptAuthentication_CredencialesValidas_RetornaAutenticacion() throws Exception {

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setContent(
                """
                {
                    "username": "usuario",
                    "password": "123456"
                }
                """.getBytes(StandardCharsets.UTF_8)
            );

            Authentication autenticacionEsperada = new UsernamePasswordAuthenticationToken("usuario", "123456", List.of(new SimpleGrantedAuthority("ROLE_USUARIO")));

            when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(autenticacionEsperada);

            Authentication resultado =
                jwtAuthenticationFilter.attemptAuthentication(request, null);

            assertEquals(autenticacionEsperada, resultado);

            ArgumentCaptor<Authentication> captor = ArgumentCaptor.forClass(Authentication.class);

            verify(authenticationManager).authenticate(captor.capture());

            assertEquals("usuario", captor.getValue().getPrincipal());
            assertEquals("123456", captor.getValue().getCredentials());
        }


        @Test
        @DisplayName("Lanza BadCredentialsException cuando las credenciales están incompletas")
        void attemptAuthentication_CredencialesIncompletas_LanzaExcepcion() {

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setContent(
                """
                {
                    "username": "",
                    "password": ""
                }
                """.getBytes(StandardCharsets.UTF_8)
            );

            assertThrows(BadCredentialsException.class, () -> 
                jwtAuthenticationFilter.attemptAuthentication(request, null));

            verify(authenticationManager, never())
                .authenticate(any(Authentication.class));
        }


        @Test
        @DisplayName("Lanza StreamReadException cuando el JSON es incorrecto")
        void attemptAuthentication_JsonIncorrecto_LanzaExcepcion() {

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setContent(
                "{ json incorrecto }".getBytes(StandardCharsets.UTF_8)
            );

            assertThrows(StreamReadException.class, () ->
                jwtAuthenticationFilter.attemptAuthentication(request, null)
            );

            verify(authenticationManager, never())
                .authenticate(any(Authentication.class));
        }
    }


    @Nested
    @DisplayName("Autenticación exitosa")
    class AutenticacionExitosa {


        @Test
        @DisplayName("Genera el JWT y devuelve los datos de inicio de sesión")
        void successfulAuthentication_UsuarioAutenticado_GeneraToken() throws Exception {

            UserDetails usuario = User.withUsername("usuario")
                .password("passwordEncriptada")
                .authorities("ROLE_USUARIO", "ROLE_ADMINISTRADOR")
                .build();

            Authentication authentication = new UsernamePasswordAuthenticationToken(
                    usuario,
                    null,
                    usuario.getAuthorities()
                );

            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();

            jwtAuthenticationFilter.successfulAuthentication(
                request,
                response,
                null,
                authentication
            );

            assertEquals(200, response.getStatus());
            assertTrue(response.getContentType().startsWith("application/json"));

            String encabezado = response.getHeader("Authorization");

            assertNotNull(encabezado);
            assertTrue(encabezado.startsWith("Bearer "));

            String token = encabezado.substring("Bearer ".length());

            Claims claims = Jwts.parser()
                .verifyWith(TokenJwtConfig.SECRET_KEY)
                .build()
                .parseSignedClaims(token)
                .getPayload();

            assertEquals("usuario", claims.getSubject());

            List<?> authorities = claims.get("authorities", List.class);

            assertTrue(authorities.contains("ROLE_USUARIO"));
            assertTrue(authorities.contains("ROLE_ADMINISTRADOR"));

            String contenido = response.getContentAsString();

            assertTrue(contenido.contains("usuario"));
            assertTrue(contenido.contains("has iniciado sesión con éxito"));
            assertTrue(contenido.contains(token));
        }
    }


    @Nested
    @DisplayName("Autenticación fallida")
    class AutenticacionFallida {


        @Test
        @DisplayName("Devuelve HTTP 401 y el mensaje de error")
        void unsuccessfulAuthentication_CredencialesIncorrectas_Retorna401() throws Exception {

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRequestURI("/api/auth/login");

            MockHttpServletResponse response = new MockHttpServletResponse();

            jwtAuthenticationFilter.unsuccessfulAuthentication(
                request,
                response,
                new BadCredentialsException("Credenciales incorrectas")
            );

            assertEquals(401, response.getStatus());
            assertTrue(response.getContentType().startsWith("application/json"));

            String contenido = response.getContentAsString();

            assertTrue(contenido.contains("Error de autenticación"));
            assertTrue(contenido.contains("El usuario o la contraseña son incorrectos"));
            assertTrue(contenido.contains("/api/auth/login"));
        }
    }
}
