package com.selvora.presentation.api;

import com.selvora.application.auth.AuthService;
import com.selvora.application.dto.auth.AuthResponse;
import com.selvora.application.dto.auth.LoginRequest;
import com.selvora.application.dto.auth.RegisterRequest;
import com.selvora.domain.user.User;
import com.selvora.infrastructure.security.JwtTokenProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Slf4j
@Tag(name = "Auth", description = "Registration and login — the only endpoints that don't require a Bearer token")
public class AuthController {

    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthController(AuthService authService, JwtTokenProvider jwtTokenProvider) {
        this.authService = authService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Operation(summary = "Register", description = "Creates a new user account.")
    @SecurityRequirements
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        User user = authService.register(request.getUsername(), request.getEmail(), request.getPassword());
        log.info("User registered: {}", user.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED).body(
                AuthResponse.builder()
                        .userId(user.getId())
                        .username(user.getUsername())
                        .email(user.getEmail())
                        .message("User registered successfully")
                        .build()
        );
    }

    @Operation(summary = "Login", description = "Authenticates and returns a Bearer JWT to use on every subsequent request.")
    @SecurityRequirements
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        String token = authService.login(request.getUsername(), request.getPassword());
        Long userId = jwtTokenProvider.getUserIdFromToken(token);
        User user = authService.getUserById(userId);
        log.info("User logged in: {}", user.getUsername());
        return ResponseEntity.ok(
                AuthResponse.builder()
                        .userId(user.getId())
                        .username(user.getUsername())
                        .email(user.getEmail())
                        .token(token)
                        .message("Login successful")
                        .build()
        );
    }
}
