package com.segcaldessof.uniondegamers.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

import java.util.Date;
import java.util.List;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas de JwtValidationFilter")
class JwtValidationFilterTest {

    private JwtValidationFilter jwtValidationFilter;

    @Mock
    private FilterChain filterChain;

    @BeforeEach
    void setUp() {
        jwtValidationFilter = new JwtValidationFilter();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private MockHttpServletRequest crearRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/prueba");
        return request;
    }

    private String crearToken(List<?> authorities) {
        return Jwts
            .builder()
                .subject("usuario")
                .claim("authorities", authorities)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600000))
                .signWith(TokenJwtConfig.SECRET_KEY)
            .compact();
    }

    private String crearTokenExpirado() {
        return Jwts
            .builder()
                .subject("usuario")
                .claim("authorities", List.of("ROLE_USUARIO"))
                .issuedAt(new Date(System.currentTimeMillis() - 7200000))
                .expiration(new Date(System.currentTimeMillis() - 3600000))
                .signWith(TokenJwtConfig.SECRET_KEY)
            .compact();
    }

    private String crearTokenFirmaIncorrecta() {
        SecretKey otraClave = Jwts.SIG.HS256.key().build();

        return Jwts
            .builder()
                .subject("usuario")
                .claim("authorities", List.of("ROLE_USUARIO"))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600000))
                .signWith(otraClave)
            .compact();
    }

    private void comprobarRespuesta401(MockHttpServletRequest request, MockHttpServletResponse response) throws Exception {

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentType().startsWith("application/json"));

        String contenido = response.getContentAsString();

        assertTrue(contenido.contains("El token JWT no es válido o ha expirado"));
        assertTrue(contenido.contains("/api/prueba"));

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        verify(filterChain, never()).doFilter(request, response);
    }


    @Nested
    @DisplayName("Validación del encabezado")
    class ValidacionEncabezado {


        @Test
        @DisplayName("Continúa cuando no existe encabezado Authorization")
        void doFilterInternal_SinHeader_ContinuaCadena() throws Exception {

            MockHttpServletRequest request = crearRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();

            jwtValidationFilter.doFilterInternal(request, response, filterChain);

            verify(filterChain).doFilter(request, response);
            assertNull(SecurityContextHolder.getContext().getAuthentication());
        }


        @Test
        @DisplayName("Continúa cuando el encabezado no comienza con Bearer")
        void doFilterInternal_HeaderIncorrecto_ContinuaCadena() throws Exception {

            MockHttpServletRequest request = crearRequest();
            request.addHeader("Authorization", "Basic token");

            MockHttpServletResponse response = new MockHttpServletResponse();

            jwtValidationFilter.doFilterInternal(request, response, filterChain);

            verify(filterChain).doFilter(request, response);
            assertNull(SecurityContextHolder.getContext().getAuthentication());
        }
    }


    @Nested
    @DisplayName("Validación del token JWT")
    class ValidacionToken {


        @Test
        @DisplayName("Establece autenticación cuando el token es válido")
        void doFilterInternal_TokenValido_EstableceAutenticacion() throws Exception {

            MockHttpServletRequest request = crearRequest();
            String token = crearToken(List.of("ROLE_USUARIO", "ROLE_ADMINISTRADOR"));

            request.addHeader(
                TokenJwtConfig.HEADER_AUTHORIZATION,
                TokenJwtConfig.PREFIX_TOKEN + token
            );

            MockHttpServletResponse response = new MockHttpServletResponse();

            jwtValidationFilter.doFilterInternal(request, response, filterChain);

            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

            assertNotNull(authentication);
            assertEquals("usuario", authentication.getPrincipal());

            assertTrue(authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_USUARIO")));

            assertTrue(authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR")));

            verify(filterChain).doFilter(request, response);
        }


        @Test
        @DisplayName("Retorna 401 cuando el token está expirado")
        void doFilterInternal_TokenExpirado_Retorna401() throws Exception {

            MockHttpServletRequest request = crearRequest();
            request.addHeader(TokenJwtConfig.HEADER_AUTHORIZATION, TokenJwtConfig.PREFIX_TOKEN + crearTokenExpirado());

            MockHttpServletResponse response = new MockHttpServletResponse();

            jwtValidationFilter.doFilterInternal(request, response, filterChain);

            comprobarRespuesta401(request, response);
        }


        @Test
        @DisplayName("Retorna 401 cuando la firma del token es incorrecta")
        void doFilterInternal_FirmaIncorrecta_Retorna401() throws Exception {

            MockHttpServletRequest request = crearRequest();
            request.addHeader(TokenJwtConfig.HEADER_AUTHORIZATION,TokenJwtConfig.PREFIX_TOKEN + crearTokenFirmaIncorrecta());

            MockHttpServletResponse response = new MockHttpServletResponse();

            jwtValidationFilter.doFilterInternal(request, response, filterChain);

            comprobarRespuesta401(request, response);
        }

        @Test
        @DisplayName("Retorna 401 cuando el token está mal formado")
        void doFilterInternal_TokenMalformado_Retorna401() throws Exception {

            MockHttpServletRequest request = crearRequest();
            request.addHeader(TokenJwtConfig.HEADER_AUTHORIZATION,TokenJwtConfig.PREFIX_TOKEN + "token.invalido");

            MockHttpServletResponse response = new MockHttpServletResponse();

            jwtValidationFilter.doFilterInternal(request, response, filterChain);

            comprobarRespuesta401(request, response);
        }
    }


    @Nested
    @DisplayName("Validación de authorities")
    class ValidacionAuthorities {


        @Test
        @DisplayName("Retorna 401 cuando el token no contiene authorities")
        void doFilterInternal_SinAuthorities_Retorna401() throws Exception {

            String token = Jwts
                .builder()
                    .subject("usuario")
                    .issuedAt(new Date())
                    .expiration(new Date(System.currentTimeMillis() + 3600000))
                    .signWith(TokenJwtConfig.SECRET_KEY)
                .compact();

            MockHttpServletRequest request = crearRequest();
            request.addHeader(TokenJwtConfig.HEADER_AUTHORIZATION,TokenJwtConfig.PREFIX_TOKEN + token);

            MockHttpServletResponse response = new MockHttpServletResponse();

            jwtValidationFilter.doFilterInternal(request, response, filterChain);

            comprobarRespuesta401(request, response);
        }

        @Test
        @DisplayName("Retorna 401 cuando authorities no contiene cadenas")
        void doFilterInternal_AuthoritiesInvalidas_Retorna401() throws Exception {

            String token = Jwts
                .builder()
                    .subject("usuario")
                    .claim("authorities", List.of(123, 456))
                    .issuedAt(new Date())
                    .expiration(new Date(System.currentTimeMillis() + 3600000))
                    .signWith(TokenJwtConfig.SECRET_KEY)
                .compact();

            MockHttpServletRequest request = crearRequest();
            request.addHeader(TokenJwtConfig.HEADER_AUTHORIZATION,TokenJwtConfig.PREFIX_TOKEN + token);

            MockHttpServletResponse response = new MockHttpServletResponse();

            jwtValidationFilter.doFilterInternal(request, response, filterChain);

            comprobarRespuesta401(request, response);
        }

        @Test
        @DisplayName("Limpia el contexto cuando el token es inválido")
        void doFilterInternal_TokenInvalido_LimpiaContexto() throws Exception {

            SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                    "usuario-anterior",
                    null,
                    List.of()
                )
            );

            MockHttpServletRequest request = crearRequest();
            request.addHeader(TokenJwtConfig.HEADER_AUTHORIZATION,TokenJwtConfig.PREFIX_TOKEN + "token.invalido");

            MockHttpServletResponse response = new MockHttpServletResponse();

            jwtValidationFilter.doFilterInternal(request, response, filterChain);

            assertNull(SecurityContextHolder.getContext().getAuthentication());
            assertEquals(401, response.getStatus());
        }
    }
}
