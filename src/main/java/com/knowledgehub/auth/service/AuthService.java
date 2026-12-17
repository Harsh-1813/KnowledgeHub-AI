package com.knowledgehub.auth.service;

import com.knowledgehub.auth.dto.RegisterRequest;
import com.knowledgehub.auth.dto.RegisterResponse;
import com.knowledgehub.common.exception.EmailAlreadyExistsException;
import com.knowledgehub.users.Role;
import com.knowledgehub.users.entity.User;
import com.knowledgehub.users.repository.UserRepository;
import com.knowledgehub.auth.dto.LoginRequest;
import com.knowledgehub.auth.dto.LoginResponse;
import com.knowledgehub.common.exception.InvalidCredentialsException;
import com.knowledgehub.auth.security.CustomUserDetails;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long expirationMs;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            @Value("${app.jwt.expiration-ms}") long expirationMs,
            AuthenticationManager authenticationManager
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.expirationMs = expirationMs;
        this.authenticationManager = authenticationManager;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        String normalizedEmail = request.email()
                .trim()
                .toLowerCase(java.util.Locale.ROOT);

//        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
//                .orElseThrow(() -> new InvalidCredentialsException(
//                        "Invalid email or password"
//                ));
//
//        if (!passwordEncoder.matches(
//                request.password(),
//                user.getPasswordHash()
//        )) {
//            throw new InvalidCredentialsException(
//                    "Invalid email or password"
//            );
//        }
// instead of the above code we will use authentication manager from spring security

        Authentication authentication=
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                normalizedEmail,
                                request.password()
                        )
                );

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();
        //getPrincipal() retrieves the authenticated user's identity.

        User user = userDetails.getUser();

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                token,
                "Bearer",
                expirationMs / 1000,
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name()
        );
    }
    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        String normalizedEmail = request.email()
                .trim()
                .toLowerCase(java.util.Locale.ROOT);

        // 1. Check for duplicate email
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new EmailAlreadyExistsException(
                    "An account with this email already exists"
            );
        }

        User user = User.create(
                request.name().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                Role.USER
        );
// removed this as User is protected and we made another static method to solve it , used above
//        // 2. Create user entity
//        User user = new User();
//
//        user.setName(request.name().trim());
//        user.setEmail(normalizedEmail);
//
//        // 3. Hash password
//        user.setPasswordHash(
//                passwordEncoder.encode(request.password())
//        );
//
//        // 4. Assign role on the server
//        user.setRole(Role.USER);
//
        // 5. Persist user
        User savedUser = userRepository.save(user);

        // 6. Return safe response
        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getRole(),
                savedUser.getCreatedAt()
        );
    }
}
