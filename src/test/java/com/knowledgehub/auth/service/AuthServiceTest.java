package com.knowledgehub.auth.service;

import com.knowledgehub.auth.dto.RegisterRequest;
import com.knowledgehub.auth.dto.RegisterResponse;
import com.knowledgehub.common.exception.EmailAlreadyExistsException;
import com.knowledgehub.users.Role;
import com.knowledgehub.users.entity.User;
import com.knowledgehub.users.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.knowledgehub.auth.dto.LoginRequest;
import com.knowledgehub.auth.dto.LoginResponse;
import com.knowledgehub.auth.security.CustomUserDetails;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.BadCredentialsException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthenticationManager authenticationManager;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtService = mock(JwtService.class);
        authenticationManager = mock(AuthenticationManager.class);

        authService = new AuthService(
                userRepository,
                passwordEncoder,
                jwtService,
                900000,
                authenticationManager
        );
    }

    @Test
    void shouldRegisterUserSuccessfully() {

        RegisterRequest request = new RegisterRequest(
                "Harsh Gupta",
                " HARSH.TEST@EXAMPLE.COM ",
                "Password123"
        );

        when(userRepository.existsByEmailIgnoreCase(
                "harsh.test@example.com"
        )).thenReturn(false);

        when(passwordEncoder.encode("Password123"))
                .thenReturn("hashedPassword");

        UUID userId = UUID.randomUUID();

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);

                    return User.create(
                            user.getName(),
                            user.getEmail(),
                            user.getPasswordHash(),
                            user.getRole()
                    );
                });

        RegisterResponse response = authService.register(request);

        assertNotNull(response);
//        assertEquals(userId, response.id());
        assertEquals("Harsh Gupta", response.name());
        assertEquals("harsh.test@example.com", response.email());
        assertEquals(Role.USER, response.role());

        verify(userRepository).existsByEmailIgnoreCase(
                "harsh.test@example.com"
        );
        verify(passwordEncoder).encode("Password123");
//        verify(userRepository).save(any(User.class));
        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();


        assertEquals("hashedPassword", savedUser.getPasswordHash());
        assertNotEquals("Password123", savedUser.getPasswordHash());
        assertEquals(Role.USER, savedUser.getRole());

        verifyNoInteractions(jwtService);
        verifyNoInteractions(authenticationManager);
    }


    @Test
    void shouldRejectRegistrationWhenEmailAlreadyExists() {

        RegisterRequest request = new RegisterRequest(
                "Harsh Gupta",
                "harsh.test@example.com",
                "Password123"
        );

        when(userRepository.existsByEmailIgnoreCase(
                "harsh.test@example.com"
        )).thenReturn(true);

        assertThrows(
                EmailAlreadyExistsException.class,
                () -> authService.register(request)
        );

        verify(userRepository).existsByEmailIgnoreCase(
                "harsh.test@example.com"
        );

        verify(userRepository, never()).save(any(User.class));

        verifyNoInteractions(passwordEncoder);
    }


    @Test
    void shouldLoginUserSuccessfully() {

        UUID userId = UUID.randomUUID();

        User user = User.create(
                "Harsh Gupta",
                "harsh.test@example.com",
                "hashedPassword",
                Role.USER
        );

        // Simulate successful Spring Security authentication
        CustomUserDetails userDetails = new CustomUserDetails(user);

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );

        when(authenticationManager.authenticate(any()))
                .thenReturn(authentication);

        when(jwtService.generateToken(user))
                .thenReturn("mock-jwt-token");

        LoginRequest request = new LoginRequest(
                " HARSH.TEST@EXAMPLE.COM ",
                "Password123"
        );

        LoginResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("mock-jwt-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(900, response.expiresIn());
        assertEquals(user.getId(), response.userId());
        assertEquals("Harsh Gupta", response.name());
        assertEquals("harsh.test@example.com", response.email());
        assertEquals("USER", response.role());

        verify(authenticationManager).authenticate(any());
        verify(jwtService).generateToken(user);

        verifyNoInteractions(userRepository);
        verifyNoInteractions(passwordEncoder);
    }


    @Test
    void shouldRejectLoginWithInvalidCredentials() {

        LoginRequest request = new LoginRequest(
                "harsh.test@example.com",
                "WrongPassword123"
        );

        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException(
                        "Invalid email or password"
                ));

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        verify(authenticationManager).authenticate(any());

        verifyNoInteractions(jwtService);
        verifyNoInteractions(userRepository);
        verifyNoInteractions(passwordEncoder);
    }


    @Test
    void shouldNormalizeEmailBeforeAuthentication() {

        LoginRequest request = new LoginRequest(
                " HARSH.TEST@EXAMPLE.COM ",
                "Password123"
        );

        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException(
                        "Invalid email or password"
                ));

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(
                        UsernamePasswordAuthenticationToken.class
                );

        verify(authenticationManager).authenticate(captor.capture());

        assertEquals(
                "harsh.test@example.com",
                captor.getValue().getPrincipal()
        );
    }


}
