package com.tixora.security;

import com.tixora.entity.Role;
import com.tixora.entity.User;
import com.tixora.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock private UserRepository userRepository;

    @Test
    void loadsAdminWithRoleAdminAuthorityAndNormalizedEmail() {
        User user = new User();
        user.setEmail("admin@example.com");
        user.setPasswordHash("encoded-password");
        user.setRole(Role.ADMIN);
        user.setEnabled(true);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user));

        UserDetails details = new CustomUserDetailsService(userRepository)
                .loadUserByUsername(" ADMIN@EXAMPLE.COM ");

        assertEquals("admin@example.com", details.getUsername());
        assertTrue(details.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")));
        assertTrue(details.isEnabled());
    }

    @Test
    void loadsCustomerWithRoleCustomerAuthority() {
        User user = new User();
        user.setEmail("customer@example.com");
        user.setPasswordHash("encoded-password");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);
        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.of(user));

        UserDetails details = new CustomUserDetailsService(userRepository)
                .loadUserByUsername("customer@example.com");

        assertTrue(details.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_CUSTOMER")));
    }

    @Test
    void disabledAccountRemainsDisabled() {
        User user = new User();
        user.setEmail("disabled@example.com");
        user.setPasswordHash("encoded-password");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(false);
        when(userRepository.findByEmail("disabled@example.com")).thenReturn(Optional.of(user));

        UserDetails details = new CustomUserDetailsService(userRepository)
                .loadUserByUsername("disabled@example.com");

        assertFalse(details.isEnabled());
    }

    @Test
    void unknownEmailThrowsUsernameNotFoundException() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> new CustomUserDetailsService(userRepository)
                        .loadUserByUsername("missing@example.com"));
    }
}
