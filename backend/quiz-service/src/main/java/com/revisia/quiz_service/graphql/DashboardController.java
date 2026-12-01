package com.revisia.quiz_service.graphql;

import com.revisia.quiz_service.graphql.DashboardTypes.*;
import com.revisia.quiz_service.model.*;
import com.revisia.quiz_service.repository.AttemptRepository;
import com.revisia.quiz_service.repository.QuizRepository;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Controller   // contrôleur GraphQL (pas @RestController)
public class DashboardController {

    private final QuizRepository quizRepo;
    private final AttemptRepository attemptRepo;

    public DashboardController(QuizRepository quizRepo, AttemptRepository attemptRepo) {
        this.quizRepo = quizRepo;
        this.attemptRepo = attemptRepo;
    }

    private Long userId(Jwt jwt) { return ((Number) jwt.getClaim("userId")).longValue(); }

    private static int percent(Attempt a) { return a.getTotal() == 0 ? 0 : a.getScore() * 100 / a.getTotal(); }

    // ===== Query.dashboard =====
    @QueryMapping
    @Transactional(readOnly = true)
    public TeacherDashboard dashboard(@AuthenticationPrincipal Jwt jwt) {
        List<Quiz> quizzes = quizRepo.findByTeacherIdOrderByCreatedAtDesc(userId(jwt));

        List<QuizStats> stats = quizzes.stream().map(this::stats).toList();
        List<Attempt> all = quizzes.stream().flatMap(q -> attemptRepo.findByQuizId(q.getId()).stream()).toList();

        return new TeacherDashboard(
                quizzes.size(),
                (int) quizzes.stream().filter(q -> q.getStatus() == QuizStatus.PUBLISHED).count(),
                all.size(),
                round(all.stream().mapToInt(DashboardController::percent).average().orElse(0)),
                stats);
    }

    // ===== Query.quizStats(quizId) =====
    @QueryMapping
    @Transactional(readOnly = true)
    public QuizStats quizStats(@Argument Long quizId, @AuthenticationPrincipal Jwt jwt) {
        return quizRepo.findById(quizId)
                .filter(q -> q.getTeacherId().equals(userId(jwt)))   // seulement SES quiz
                .map(this::stats)
                .orElse(null);
    }

    // ===== QuizStats.mostMissed : résolu SEULEMENT si le client le demande =====
    @SchemaMapping(typeName = "QuizStats")
    @Transactional(readOnly = true)
    public List<MissedQuestion> mostMissed(QuizStats stats, @Argument int limit) {
        Quiz quiz = quizRepo.findById(stats.quizId()).orElseThrow();
        List<Attempt> attempts = attemptRepo.findByQuizId(quiz.getId());

        // questionId -> nombre d'erreurs
        Map<Long, Integer> misses = new HashMap<>();
        for (Attempt a : attempts)
            for (AttemptAnswer aa : a.getAnswers())
                if (!aa.isCorrect()) misses.merge(aa.getQuestionId(), 1, Integer::sum);

        return quiz.getQuestions().stream()
                .filter(q -> misses.getOrDefault(q.getId(), 0) > 0)
                .map(q -> {
                    int count = misses.get(q.getId());
                    return new MissedQuestion(q.getId(), q.getPosition(), q.getText(),
                            count, round(count * 100.0 / attempts.size()));
                })
                .sorted(Comparator.comparingInt(MissedQuestion::missCount).reversed())
                .limit(limit)
                .toList();
    }

    // ===== QuizStats.recentAttempts =====
    @SchemaMapping(typeName = "QuizStats")
    @Transactional(readOnly = true)
    public List<AttemptInfo> recentAttempts(QuizStats stats, @Argument int limit) {
        return attemptRepo.findByQuizId(stats.quizId()).stream()
                .sorted(Comparator.comparing(Attempt::getCreatedAt).reversed())
                .limit(limit)
                .map(a -> new AttemptInfo(a.getStudentName(), a.getScore(), a.getTotal(),
                        percent(a), a.getCreatedAt().toString()))
                .toList();
    }

    // ---------- outils ----------
    private QuizStats stats(Quiz q) {
        List<Attempt> attempts = attemptRepo.findByQuizId(q.getId());
        return new QuizStats(q.getId(), q.getTitle(), q.getStatus().name(), q.getCoverImageUrl(),
                attempts.size(),
                round(attempts.stream().mapToInt(DashboardController::percent).average().orElse(0)),
                attempts.stream().mapToInt(DashboardController::percent).max().orElse(0));
    }

    private static double round(double v) { return Math.round(v * 10) / 10.0; }
}