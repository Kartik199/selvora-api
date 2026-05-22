package com.selvora.application.auth;

import com.selvora.domain.user.User;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.infrastructure.repository.UserRepository;
import com.selvora.infrastructure.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@selvora.in")
                .password("$2a$10$hashedpassword")
                .build();
    }

    @Test
    void register_success() {
        when(userRepository.existsByUsername("testuser")).thenReturn(false);
        when(userRepository.existsByEmail("test@selvora.in")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("$2a$10$hashed");
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        User result = authService.register("testuser", "test@selvora.in", "password123");

        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        assertEquals("test@selvora.in", result.getEmail());
        verify(passwordEncoder).encode("password123");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_duplicateUsername_throws() {
        when(userRepository.existsByUsername("testuser")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () ->
                authService.register("testuser", "test@selvora.in", "password123"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_duplicateEmail_throws() {
        when(userRepository.existsByUsername("testuser")).thenReturn(false);
        when(userRepository.existsByEmail("test@selvora.in")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () ->
                authService.register("testuser", "test@selvora.in", "password123"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_success_returnsToken() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("password123", testUser.getPassword())).thenReturn(true);
        when(jwtTokenProvider.generateToken(1L, "testuser")).thenReturn("signed.jwt.token");

        String token = authService.login("testuser", "password123");

        assertEquals("signed.jwt.token", token);
        verify(jwtTokenProvider).generateToken(1L, "testuser");
    }

    @Test
    void login_wrongPassword_throwsUnauthorized() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrongpass", testUser.getPassword())).thenReturn(false);

        assertThrows(UnauthorizedException.class, () ->
                authService.login("testuser", "wrongpass"));
        verify(jwtTokenProvider, never()).generateToken(any(), any());
    }

    @Test
    void login_userNotFound_throwsUnauthorized() {
        when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () ->
                authService.login("nobody", "password123"));
        verify(jwtTokenProvider, never()).generateToken(any(), any());
    }
}
