package com.financas.service;

import com.financas.domain.AppUser;
import com.financas.dto.AuthResponse;
import com.financas.exception.BadRequestException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AppUserService appUserService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AppUserService appUserService, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.appUserService = appUserService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse login(String username, String password) {
        AppUser user = appUserService.findByUsername(username);
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BadRequestException("Credenciais inválidas.");
        }
        return new AuthResponse(jwtService.generateToken(user.getUsername(), user.getRole()), user.getUsername(), user.getRole());
    }
}
