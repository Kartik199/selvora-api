package com.selvora.infrastructure.security;

import com.selvora.infrastructure.exception.UnauthorizedException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class CurrentUserIdArgumentResolverTest {

    private final CurrentUserIdArgumentResolver resolver = new CurrentUserIdArgumentResolver();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private static class Dummy {
        void annotated(@CurrentUserId Long userId) {}
        void unannotated(Long userId) {}
        void wrongType(@CurrentUserId String userId) {}
    }

    @Test
    void supportsParameter_annotatedLongParameter_returnsTrue() throws NoSuchMethodException {
        MethodParameter param = new MethodParameter(Dummy.class.getDeclaredMethod("annotated", Long.class), 0);
        assertTrue(resolver.supportsParameter(param));
    }

    @Test
    void supportsParameter_unannotatedParameter_returnsFalse() throws NoSuchMethodException {
        MethodParameter param = new MethodParameter(Dummy.class.getDeclaredMethod("unannotated", Long.class), 0);
        assertFalse(resolver.supportsParameter(param));
    }

    @Test
    void supportsParameter_annotatedWrongType_returnsFalse() throws NoSuchMethodException {
        MethodParameter param = new MethodParameter(Dummy.class.getDeclaredMethod("wrongType", String.class), 0);
        assertFalse(resolver.supportsParameter(param));
    }

    @Test
    void resolveArgument_authenticatedPrincipal_returnsUserId() {
        var auth = new UsernamePasswordAuthenticationToken(42L, null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);

        Object result = resolver.resolveArgument(null, null, null, null);

        assertEquals(42L, result);
    }

    @Test
    void resolveArgument_noAuthentication_throwsUnauthorized() {
        SecurityContextHolder.clearContext();
        assertThrows(UnauthorizedException.class, () -> resolver.resolveArgument(null, null, null, null));
    }

    @Test
    void resolveArgument_unauthenticated_throwsUnauthorized() {
        var auth = new UsernamePasswordAuthenticationToken(42L, null, Collections.emptyList());
        auth.setAuthenticated(false);
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertThrows(UnauthorizedException.class, () -> resolver.resolveArgument(null, null, null, null));
    }
}
