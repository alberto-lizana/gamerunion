package com.segcaldessof.uniondegamers.service;

import com.segcaldessof.uniondegamers.dto.CodigoRecuperarResponseDto;
import com.segcaldessof.uniondegamers.dto.RecuperarPasswordRequestDto;
import com.segcaldessof.uniondegamers.dto.RestablecerPasswordRequestDto;

public interface AuthService {

    CodigoRecuperarResponseDto recuperarPassword(RecuperarPasswordRequestDto request);

    void restablecerPassword(RestablecerPasswordRequestDto request);
    
}

