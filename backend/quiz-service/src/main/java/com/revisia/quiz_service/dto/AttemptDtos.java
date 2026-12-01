package com.revisia.quiz_service.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public class AttemptDtos {

    // ----- Requête : les réponses choisies par l'étudiant -----
    public record AnswerChoice(@NotNull Long questionId, Long answerId) {}

    public record SubmitRequest(@NotNull Long quizId, @NotEmpty List<AnswerChoice> answers) {}

    // ----- Réponse : la correction détaillée -----
    public record QuestionResult(Long questionId, int position, String questionText,
                                 Long chosenAnswerId, String chosenAnswerText,
                                 Long correctAnswerId, String correctAnswerText,
                                 boolean correct, String explanation) {}

    public record AttemptResult(Long id, Long quizId, String quizTitle,
                                int score, int total, int percent, Instant createdAt,
                                List<QuestionResult> details) {}

    /** Pour l'historique de l'étudiant (sans le détail). */
    public record AttemptSummary(Long id, Long quizId, String quizTitle,
                                 int score, int total, Instant createdAt) {}

    /** Ce dont l'IA a besoin pour expliquer une question. */
    public record ExplainContext(String question, String correctAnswer, String studentAnswer) {}
}
