package com.financas.controller;

import com.financas.dto.AuthRequest;
import com.financas.dto.AuthResponse;
import com.financas.dto.RegisterRequest;
import com.financas.service.AppUserService;
import com.financas.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AppUserService appUserService;
    private final AuthService authService;

    public AuthController(AppUserService appUserService, AuthService authService) {
        this.appUserService = appUserService;
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @org.springframework.web.bind.annotation.RequestBody RegisterRequest request) {
        var user = appUserService.register(request.username(), request.password(), request.role());
        return new AuthResponse(authService.login(user.getUsername(), request.password()).token(), user.getUsername(), user.getRole());
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @org.springframework.web.bind.annotation.RequestBody AuthRequest request) {
        return authService.login(request.username(), request.password());
    }
}
