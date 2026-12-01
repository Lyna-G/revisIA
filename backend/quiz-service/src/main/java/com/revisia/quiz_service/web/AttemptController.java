package com.revisia.quiz_service.web;

import com.revisia.quiz_service.dto.AttemptDtos.*;
import com.revisia.quiz_service.service.AttemptService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attempts")
public class AttemptController {

    private final AttemptService service;

    public AttemptController(AttemptService service) { this.service = service; }

    private Long userId(Jwt jwt) { return ((Number) jwt.getClaim("userId")).longValue(); }

    /** L'étudiant envoie ses réponses : il reçoit tout de suite sa note et la correction. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptResult submit(@Valid @RequestBody SubmitRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.submit(request, userId(jwt), jwt.getClaimAsString("name"));
    }

    @GetMapping("/mine")
    public List<AttemptSummary> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.mine(userId(jwt));
    }

    @GetMapping("/{id}")
    public AttemptResult one(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.get(id, userId(jwt));
    }
}