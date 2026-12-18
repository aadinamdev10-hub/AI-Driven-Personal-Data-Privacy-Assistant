package com.privacyassistant.security;

import com.privacyassistant.common.ApiException;
import com.privacyassistant.user.User;
import com.privacyassistant.user.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthController(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService,
                          AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.AuthResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole("USER");
        user.setUserCode("USR" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        User saved = userRepository.save(user);

        String token = jwtService.generateToken(saved.getEmail(), saved.getRole(), saved.getUserCode());
        return ResponseEntity.ok(new AuthDtos.AuthResponse(
                "User registered successfully",
                token,
                toSummary(saved)
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email().trim(), request.password())
            );
            User user = userRepository.findByEmailIgnoreCase(auth.getName())
                    .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "401 Unauthorized"));
            String token = jwtService.generateToken(user.getEmail(), user.getRole(), user.getUserCode());
            return ResponseEntity.ok(new AuthDtos.AuthResponse(
                    "Login successful",
                    token,
                    toSummary(user)
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "401 Unauthorized"));
        }
    }

    @GetMapping("/me")
    public ResponseEntity<AuthDtos.UserSummary> me(@AuthenticationPrincipal UserDetails principal) {
        User user = userRepository.findByEmailIgnoreCase(principal.getUsername())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return ResponseEntity.ok(toSummary(user));
    }

    public static AuthDtos.UserSummary toSummary(User u) {
        return new AuthDtos.UserSummary(
                u.getId(),
                u.getUserCode(),
                u.getName(),
                u.getEmail(),
                u.getRole(),
                u.getMaxEpsilonBudget(),
                u.getSpentEpsilon(),
                u.getRemainingEpsilon(),
                u.getDefaultEpsilon(),
                u.getQueryCount(),
                u.getMaxQueries(),
                u.getPreferredMechanism()
        );
    }
}
