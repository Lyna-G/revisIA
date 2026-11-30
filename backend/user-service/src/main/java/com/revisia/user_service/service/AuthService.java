package com.revisia.user_service.service;

import com.revisia.user_service.dto.AuthDtos.*;
import com.revisia.user_service.model.User;
import com.revisia.user_service.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class AuthService {

    private final UserRepository repo;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwtEncoder;

    public AuthService(UserRepository repo, PasswordEncoder encoder, JwtEncoder jwtEncoder) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwtEncoder = jwtEncoder;
    }

    // Inscription : vérifie que l'email est libre, chiffre le mot de passe, enregistre
    public AuthResponse register(RegisterRequest r) {
        if (repo.existsByEmail(r.email()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email déjà utilisé");
        User u = new User();
        u.setFullName(r.fullName());
        u.setEmail(r.email());
        u.setPassword(encoder.encode(r.password()));
        u.setRole(r.role());
        u.setAvatarUrl("https://i.pravatar.cc/150?u=" + r.email());
        repo.save(u);
        return toResponse(u);
    }

    // Login : cherche l'email, compare le mot de passe avec le hash BCrypt
    public AuthResponse login(LoginRequest r) {
        User u = repo.findByEmail(r.email())
                .filter(x -> encoder.matches(r.password(), x.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect"));
        return toResponse(u);
    }

    // Fabrique le JWT signé avec les infos de l'utilisateur
    private AuthResponse toResponse(User u) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("revisia")
                .issuedAt(now)
                .expiresAt(now.plus(1, ChronoUnit.DAYS))
                .subject(u.getEmail())
                .claim("userId", u.getId())
                .claim("name", u.getFullName())
                .claim("scope", u.getRole().name()) // => SCOPE_TEACHER / SCOPE_STUDENT
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new AuthResponse(token, u.getId(), u.getFullName(), u.getEmail(),
                                u.getRole().name(), u.getAvatarUrl());
    }
}