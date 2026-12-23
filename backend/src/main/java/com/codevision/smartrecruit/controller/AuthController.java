package com.codevision.smartrecruit.controller;

import com.codevision.smartrecruit.dto.AuthResponse;
import com.codevision.smartrecruit.dto.LoginRequest;
import com.codevision.smartrecruit.dto.RegisterRequest;
import com.codevision.smartrecruit.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** POST /api/auth/register (inscription) et POST /api/auth/login (connexion). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse inscrire(@Valid @RequestBody RegisterRequest demande) {
        return authService.inscrire(demande);
    }

    @PostMapping("/login")
    public AuthResponse connecter(@Valid @RequestBody LoginRequest demande) {
        return authService.connecter(demande);
    }
}
