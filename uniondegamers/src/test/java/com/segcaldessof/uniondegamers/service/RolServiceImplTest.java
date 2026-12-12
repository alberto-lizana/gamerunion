
package com.segcaldessof.uniondegamers.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.segcaldessof.uniondegamers.dto.RolNombreRequestDto;
import com.segcaldessof.uniondegamers.dto.RolResponseDto;
import com.segcaldessof.uniondegamers.enums.RolEnum;
import com.segcaldessof.uniondegamers.exception.RolNoEncontradoException;
import com.segcaldessof.uniondegamers.model.Rol;
import com.segcaldessof.uniondegamers.repository.RolRepository;

@ExtendWith(MockitoExtension.class)
class RolServiceImplTest {

    @Mock
    private RolRepository rolRepository;

    @InjectMocks
    private RolServiceImpl rolService;

    private Rol rol;

    @BeforeEach
    void setUp() {
        rol = Rol
            .builder()
                .id(1L)
                .nombre(RolEnum.ROLE_ADMINISTRADOR.name())
            .build();
    }


    @Test
    void obtenerTodos_ExistenRoles_RetornaListaDeRoles() {

        when(rolRepository.findAll()).thenReturn(List.of(rol));

        List<RolResponseDto> response = rolService.obtenerTodos();

        assertEquals(1, response.size());
        assertEquals(1L, response.get(0).idRol());
        assertEquals(RolEnum.ROLE_ADMINISTRADOR.name(), response.get(0).nombre());

        verify(rolRepository).findAll();
    }


    @Test
    void obtenerPorId_RolExiste_RetornaRol() {

        when(rolRepository.findById(1L)).thenReturn(Optional.of(rol));

        RolResponseDto response = rolService.obtenerPorId(1L);

        assertEquals(1L, response.idRol());
        assertEquals(RolEnum.ROLE_ADMINISTRADOR.name(), response.nombre());

        verify(rolRepository).findById(1L);
    }


    @Test
    void obtenerPorId_RolNoExiste_LanzaExcepcion() {

        when(rolRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(RolNoEncontradoException.class, () -> 
            rolService.obtenerPorId(1L));

        verify(rolRepository).findById(1L);
    }


    @Test
    void modificarNombre_RolExiste_ActualizaNombre() {

        RolNombreRequestDto request = RolNombreRequestDto
            .builder()
                .idRol(1L)
                .nombre(RolEnum.ROLE_MODERADOR.nombreSinPrefijo())
            .build();

        when(rolRepository.findRolById(1L)).thenReturn(Optional.of(rol));

        RolResponseDto response = rolService.modificarNombre(request);

        assertEquals(RolEnum.ROLE_MODERADOR.nombreSinPrefijo(), rol.getNombre());
        assertEquals(RolEnum.ROLE_MODERADOR.nombreSinPrefijo(), response.nombre());
        assertEquals(1L, response.idRol());

        verify(rolRepository).findRolById(1L);
    }


    @Test
    void modificarNombre_RolNoExiste_LanzaExcepcion() {

        RolNombreRequestDto request = RolNombreRequestDto
            .builder()
                .idRol(1L)
                .nombre(RolEnum.ROLE_MODERADOR.nombreSinPrefijo())
            .build();

        when(rolRepository.findRolById(1L)).thenReturn(Optional.empty());

        assertThrows(RolNoEncontradoException.class,() -> 
            rolService.modificarNombre(request));

        verify(rolRepository).findRolById(1L);
    }


    @Test
    void eliminar_RolExiste_EliminaRol() {

        when(rolRepository.deleteByIdRol(1L)).thenReturn(1);

        rolService.eliminar(1L);

        verify(rolRepository).deleteByIdRol(1L);
    }


    @Test
    void eliminar_RolNoExiste_LanzaExcepcion() {

        when(rolRepository.deleteByIdRol(1L)).thenReturn(0);

        assertThrows(RolNoEncontradoException.class,() -> 
            rolService.eliminar(1L));

        verify(rolRepository).deleteByIdRol(1L);
    }
}
