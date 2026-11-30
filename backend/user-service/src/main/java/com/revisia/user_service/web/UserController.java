package com.revisia.user_service.web;

import com.revisia.user_service.dto.AuthDtos.UserDto;
import com.revisia.user_service.model.Role;
import com.revisia.user_service.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository repo;

    public UserController(UserRepository repo) { this.repo = repo; }

    // Profil de l'utilisateur connecté (Spring lit le JWT et nous donne son contenu)
    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal Jwt jwt) {
        return repo.findByEmail(jwt.getSubject()).map(UserDto::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    // Liste des utilisateurs, filtrable par rôle : /api/users?role=STUDENT
    @GetMapping
    public List<UserDto> all(@RequestParam(required = false) Role role) {
        var users = (role == null) ? repo.findAll() : repo.findByRole(role);
        return users.stream().map(UserDto::from).toList();
    }
}