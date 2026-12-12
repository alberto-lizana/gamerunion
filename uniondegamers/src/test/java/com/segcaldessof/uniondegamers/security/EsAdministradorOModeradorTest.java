package com.segcaldessof.uniondegamers.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.segcaldessof.uniondegamers.enums.RolEnum;

@DisplayName("EsAdministradorOModerador")
class EsAdministradorOModeradorTest {

    private EsAdministradorOModerador comprobador;

    @BeforeEach
    void setUp() {
        comprobador = new EsAdministradorOModerador();
    }

    private Authentication crearAuthentication(RolEnum... roles) {
        return new UsernamePasswordAuthenticationToken(
            "usuario",
            null,
            java.util.Arrays.stream(roles)
                .map(rol -> new SimpleGrantedAuthority(rol.name()))
                .toList()
        );
    }


    @Nested
    @DisplayName("Comprobar permisos")
    class Comprobar {


        @Test
        @DisplayName("Devuelve false cuando la autenticación es null")
        void comprobar_AutenticacionNula_RetornaFalse() {
            assertFalse(comprobador.comprobar(null));
        }


        @Test
        @DisplayName("Devuelve true cuando tiene rol administrador")
        void comprobar_Administrador_RetornaTrue() {
            Authentication authentication =
                crearAuthentication(RolEnum.ROLE_ADMINISTRADOR);

            assertTrue(comprobador.comprobar(authentication));
        }


        @Test
        @DisplayName("Devuelve true cuando tiene rol moderador")
        void comprobar_Moderador_RetornaTrue() {
            Authentication authentication =
                crearAuthentication(RolEnum.ROLE_MODERADOR);

            assertTrue(comprobador.comprobar(authentication));
        }


        @Test
        @DisplayName("Devuelve false cuando tiene rol usuario")
        void comprobar_UsuarioNormal_RetornaFalse() {
            Authentication authentication =
                crearAuthentication(RolEnum.ROLE_USUARIO);

            assertFalse(comprobador.comprobar(authentication));
        }
        

        @Test
        @DisplayName("Devuelve true cuando tiene ambos roles permitidos")
        void comprobar_AdministradorYModerador_RetornaTrue() {
            Authentication authentication = crearAuthentication(
                RolEnum.ROLE_ADMINISTRADOR,
                RolEnum.ROLE_MODERADOR
            );

            assertTrue(comprobador.comprobar(authentication));
        }
    }
}
