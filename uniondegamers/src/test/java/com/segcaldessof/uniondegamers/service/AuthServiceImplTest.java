
package com.segcaldessof.uniondegamers.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import com.segcaldessof.uniondegamers.dto.RecuperarPasswordRequestDto;
import com.segcaldessof.uniondegamers.dto.RestablecerPasswordRequestDto;
import com.segcaldessof.uniondegamers.dto.CodigoRecuperarResponseDto;
import com.segcaldessof.uniondegamers.model.Usuario;
import com.segcaldessof.uniondegamers.model.PasswordResetToken;

import com.segcaldessof.uniondegamers.repository.UsuarioRepository;
import com.segcaldessof.uniondegamers.repository.PasswordResetTokenRepository;

import com.segcaldessof.uniondegamers.security.PasswordConfig;
import com.segcaldessof.uniondegamers.exception.CodigoExpiradoException;
import com.segcaldessof.uniondegamers.exception.CodigoInvalidoException;
import com.segcaldessof.uniondegamers.exception.UsuarioNoEncontradoException;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private PasswordConfig passwordConfig;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthServiceImpl authService;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = Usuario
            .builder()
                .id(1L)
                .email("alberto@gmail.com")
                .password("passwordAnterior")
            .build();
    }


    @Test
    void recuperarPassword_UsuarioNoExiste_LanzaExcepcion() {

        RecuperarPasswordRequestDto request = new RecuperarPasswordRequestDto("alberto@gmail.com");

        when(usuarioRepository.findByEmail(request.email())).thenReturn(Optional.empty());

        assertThrows(UsuarioNoEncontradoException.class,() -> 
            authService.recuperarPassword(request)
        );

        verify(usuarioRepository).findByEmail(request.email());

        verifyNoInteractions(passwordResetTokenRepository);
    }


    @Test
    void recuperarPassword_UsuarioExisteSinToken_CreaNuevoToken() {

        RecuperarPasswordRequestDto request = new RecuperarPasswordRequestDto("alberto@gmail.com");

        when(usuarioRepository.findByEmail(request.email()))
            .thenReturn(Optional.of(usuario));

        when(passwordResetTokenRepository.encontrarCodigoPorIdUsuario(1L))
            .thenReturn(Optional.empty());

        when(passwordResetTokenRepository.save(any(PasswordResetToken.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        CodigoRecuperarResponseDto response = authService.recuperarPassword(request);

        assertNotNull(response);
        assertNotNull(response.codigoString());
        assertTrue(response.codigoString().matches("\\d{6}"));

        verify(passwordResetTokenRepository).save(any(PasswordResetToken.class));
    }


    @Test
    void recuperarPassword_UsuarioExisteConToken_ActualizaToken() {

        RecuperarPasswordRequestDto request = new RecuperarPasswordRequestDto("alberto@gmail.com");

        PasswordResetToken tokenExistente = PasswordResetToken
            .builder()
                .id(10L)
                .token("123456")
                .usuario(usuario)
            .build();

        when(usuarioRepository.findByEmail(request.email()))
            .thenReturn(Optional.of(usuario));

        when(passwordResetTokenRepository.encontrarCodigoPorIdUsuario(1L))
            .thenReturn(Optional.of(tokenExistente));

        when(passwordResetTokenRepository.save(tokenExistente))
            .thenReturn(tokenExistente);

        CodigoRecuperarResponseDto response = authService.recuperarPassword(request);

        assertNotNull(response);
        assertNotEquals("123456", response.codigoString());
        assertTrue(response.codigoString().matches("\\d{6}"));

        verify(passwordResetTokenRepository).save(tokenExistente);
    }


    @Test
    void restablecerPassword_CodigoNoExiste_LanzaExcepcion() {

        RestablecerPasswordRequestDto request = new RestablecerPasswordRequestDto(
            "alberto@gmail.com", "123456", "NuevaPassword!123"
        );

        when(passwordResetTokenRepository.encontrarPorToken(request.codigo()))
            .thenReturn(Optional.empty());

        assertThrows(CodigoInvalidoException.class,
            () -> authService.restablecerPassword(request));

        verify(passwordResetTokenRepository).encontrarPorToken(request.codigo());
        verifyNoInteractions(usuarioRepository);
        verifyNoInteractions(passwordConfig);
    }


    @Test
    void restablecerPassword_CodigoExpirado_LanzaExcepcion() {

        RestablecerPasswordRequestDto request = new RestablecerPasswordRequestDto(
            "alberto@gmail.com", "123456", "NuevaPassword!123"
        );

        PasswordResetToken resetToken = PasswordResetToken
            .builder()
                .token("123456")
                .expiracion(LocalDateTime.now().minusMinutes(1))
                .usuario(usuario)
            .build();

        when(passwordResetTokenRepository.encontrarPorToken(request.codigo()))
            .thenReturn(Optional.of(resetToken));

        assertThrows(CodigoExpiradoException.class,() 
            -> authService.restablecerPassword(request));

        verifyNoInteractions(usuarioRepository);
        verifyNoInteractions(passwordConfig);
        verify(passwordResetTokenRepository, never()).delete(resetToken);
    }
    

    @Test
    void restablecerPassword_EmailIncorrecto_LanzaExcepcion() {

        RestablecerPasswordRequestDto request = new RestablecerPasswordRequestDto(
            "otro@gmail.com", "123456", "NuevaPassword!123"
        );

        PasswordResetToken resetToken = PasswordResetToken
            .builder()
                .token("123456")
                .expiracion(LocalDateTime.now().plusMinutes(10))
                .usuario(usuario)
            .build();

        when(passwordResetTokenRepository.encontrarPorToken(request.codigo()))
            .thenReturn(Optional.of(resetToken));

        assertThrows(CodigoInvalidoException.class, () -> 
            authService.restablecerPassword(request));

        verifyNoInteractions(passwordConfig);
        verifyNoInteractions(usuarioRepository);
        verify(passwordResetTokenRepository, never()).delete(resetToken);
    }

    
    @Test
    void restablecerPassword_DatosCorrectos_ActualizaPasswordYEliminaToken() {

        RestablecerPasswordRequestDto request = new RestablecerPasswordRequestDto(
            "alberto@gmail.com", "123456", "NuevaPassword!123"
        );

        PasswordResetToken resetToken = PasswordResetToken.builder()
            .token("123456")
            .expiracion(LocalDateTime.now().plusMinutes(10))
            .usuario(usuario)
            .build();

        when(passwordResetTokenRepository.encontrarPorToken(request.codigo()))
            .thenReturn(Optional.of(resetToken));

        when(passwordConfig.passwordEncoder()).thenReturn(passwordEncoder);
        when(passwordEncoder.encode(request.nuevaPassword())).thenReturn("passwordEncriptada");

        authService.restablecerPassword(request);

        assertEquals("passwordEncriptada", usuario.getPassword());

        verify(passwordEncoder).encode(request.nuevaPassword());
        verify(usuarioRepository).save(usuario);
        verify(passwordResetTokenRepository).delete(resetToken);
    }
}
