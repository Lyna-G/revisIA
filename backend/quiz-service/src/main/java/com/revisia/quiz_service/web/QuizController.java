package com.revisia.quiz_service.web;

import com.revisia.quiz_service.dto.QuizDtos.*;
import com.revisia.quiz_service.model.Quiz;
import com.revisia.quiz_service.model.QuizStatus;
import com.revisia.quiz_service.service.QuizService;
import com.revisia.quiz_service.service.SimulationService;         
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;                                                

@RestController
@RequestMapping("/api/quizzes")
public class QuizController {

    private final QuizService service;
    private final SimulationService simulation;                     

    public QuizController(QuizService service, SimulationService simulation) {   
        this.service = service;
        this.simulation = simulation;
    }

    private Long userId(Jwt jwt) { return ((Number) jwt.getClaim("userId")).longValue(); }
    private boolean isTeacher(Jwt jwt) { return "TEACHER".equals(jwt.getClaimAsString("scope")); }

    // ===== ENSEIGNANT =====

    /** Lance la génération : répond 202 Accepted tout de suite, l'IA travaille en arrière-plan. */
    @PostMapping("/generate")
    public ResponseEntity<QuizDto> generate(@Valid @RequestBody GenerateRequest request,
                                            @AuthenticationPrincipal Jwt jwt) {
        Quiz quiz = service.create(request, userId(jwt), jwt.getTokenValue());
        return ResponseEntity.accepted().body(QuizDto.summary(quiz));
    }

    @GetMapping("/mine")
    public List<QuizDto> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.byTeacher(userId(jwt)).stream().map(QuizDto::summary).toList();
    }

    @PutMapping("/{id}/questions/{questionId}")
    public QuizDto updateQuestion(@PathVariable Long id, @PathVariable Long questionId,
                                  @Valid @RequestBody QuestionUpdate update, @AuthenticationPrincipal Jwt jwt) {
        return QuizDto.full(service.updateQuestion(id, questionId, update, userId(jwt)));
    }

    @DeleteMapping("/{id}/questions/{questionId}")
    public QuizDto deleteQuestion(@PathVariable Long id, @PathVariable Long questionId,
                                  @AuthenticationPrincipal Jwt jwt) {
        return QuizDto.full(service.deleteQuestion(id, questionId, userId(jwt)));
    }

    @PostMapping("/{id}/publish")
    public QuizDto publish(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return QuizDto.summary(service.publish(id, userId(jwt)));
    }

    /** 🆕 Données de démo : chaque étudiant passe le quiz avec un niveau aléatoire. */
    @PostMapping("/{id}/simulate")
    public Map<String, Object> simulate(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        int count = simulation.simulate(id, userId(jwt), jwt.getTokenValue());
        return Map.of("quizId", id, "simulatedAttempts", count);
    }

    // ===== ENSEIGNANT + ÉTUDIANT =====

    /** Liste des quiz publiés (pour les étudiants). */
    @GetMapping("/published")
    public List<QuizDto> published() {
        return service.published().stream().map(QuizDto::summary).toList();
    }

    /** Détail d'un quiz : vue complète pour son enseignant, vue "sans réponses" pour un étudiant. */
    @GetMapping("/{id}")
    public QuizDto one(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        Quiz quiz = service.get(id);
        if (isTeacher(jwt)) {
            service.checkOwner(quiz, userId(jwt));
            return QuizDto.full(quiz);
        }
        if (quiz.getStatus() != QuizStatus.PUBLISHED)   // un étudiant ne voit JAMAIS un brouillon
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz introuvable");
        return QuizDto.forStudent(quiz);
    }
}