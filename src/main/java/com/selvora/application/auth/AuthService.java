package com.selvora.application.auth;

import com.selvora.domain.user.User;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.infrastructure.repository.UserRepository;
import com.selvora.infrastructure.security.JwtTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class AuthService {
    private final UserRepository userRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;


    public AuthService(UserRepository userRepository, JwtTokenProvider jwtTokenProvider, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(String username, String email, String password) {
        if (userRepository.existsByUsername(username) || userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Username or email already registered");
        }
        User user = User.builder().username(username).email(email).password(passwordEncoder.encode(password)).build();
        return userRepository.save(user);
    }

    public String login(String username, String password) {
        User user = userRepository.findByUsername(username).orElseGet(() -> {
            log.warn("Failed login attempt — unknown username: {}", username);
            throw new UnauthorizedException("Invalid username or password");
        });

        if (!passwordEncoder.matches(password, user.getPassword())) {
            log.warn("Failed login attempt — wrong password for username: {}", username);
            throw new UnauthorizedException("Invalid username or password");
        }

        return jwtTokenProvider.generateToken(user.getId(), user.getUsername());
    }

    public User getUserById(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
