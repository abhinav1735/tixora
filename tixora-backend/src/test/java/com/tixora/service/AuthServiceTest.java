package com.tixora.service;

import com.tixora.dto.auth.AuthResponse;
import com.tixora.dto.auth.LoginRequest;
import com.tixora.dto.auth.RegisterRequest;
import com.tixora.entity.Role;
import com.tixora.entity.User;
import com.tixora.repository.UserRepository;
import com.tixora.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository, passwordEncoder, authenticationManager, jwtService
        );
    }

    @Test
    void registerNormalizesEmailAndAlwaysCreatesCustomer() {
        RegisterRequest request = new RegisterRequest(
                "  Abhinav Kumawat  ", "  ABHINAV@example.com ", "Password123"
        );
        when(userRepository.existsByEmail("abhinav@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generateToken("abhinav@example.com", "CUSTOMER"))
                .thenReturn("test-jwt");

        AuthResponse response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertEquals("Abhinav Kumawat", savedUser.getFullName());
        assertEquals("abhinav@example.com", savedUser.getEmail());
        assertEquals("encoded-password", savedUser.getPasswordHash());
        assertEquals(Role.CUSTOMER, savedUser.getRole());
        assertTrue(savedUser.isEnabled());
        assertEquals("test-jwt", response.accessToken());
        assertEquals(Role.CUSTOMER, response.role());
        verify(passwordEncoder).encode("Password123");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(new RegisterRequest(
                        "Test User", "TAKEN@example.com", "Password123"
                ))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    void loginNormalizesEmailAuthenticatesAndReturnsToken() {
        LoginRequest request = new LoginRequest(" USER@example.com ", "Password123");
        User user = new User();
        user.setFullName("Test User");
        user.setEmail("user@example.com");
        user.setRole(Role.ADMIN);
        user.setEnabled(true);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(UsernamePasswordAuthenticationToken.authenticated(
                        "user@example.com", null, java.util.List.of()
                ));
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken("user@example.com", "ADMIN")).thenReturn("admin-jwt");

        AuthResponse response = authService.login(request);

        verify(authenticationManager).authenticate(argThat(token ->
                "user@example.com".equals(token.getPrincipal())
                        && "Password123".equals(token.getCredentials())
        ));
        assertEquals("admin-jwt", response.accessToken());
        assertEquals(Role.ADMIN, response.role());
    }

    @Test
    void loginDoesNotIssueTokenWhenAuthenticationFails() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new org.springframework.security.authentication.BadCredentialsException("Bad credentials"));

        assertThrows(org.springframework.security.authentication.BadCredentialsException.class,
                () -> authService.login(new LoginRequest("user@example.com", "wrong")));

        verifyNoInteractions(jwtService);
        verify(userRepository, never()).findByEmail(anyString());
    }
}
