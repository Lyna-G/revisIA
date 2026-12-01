package com.revisia.quiz_service.dto;

import com.revisia.quiz_service.model.Quiz;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

public class QuizDtos {

    // ----- Requêtes reçues -----
    public record GenerateRequest(@NotNull Long courseId,
                                  @NotBlank String title,
                                  @Min(5) @Max(20) int questionCount,
                                  @NotBlank String difficulty) {}

    public record AnswerUpdate(@NotBlank String text, boolean correct) {}

    public record QuestionUpdate(@NotBlank String text, String explanation,
                                 @NotEmpty List<AnswerUpdate> answers) {}

    // ----- Réponses envoyées -----
    public record AnswerDto(Long id, String text, Boolean correct) {}

    public record QuestionDto(Long id, int position, String text, String explanation,
                              List<AnswerDto> answers) {}

    public record QuizDto(Long id, String title, Long courseId, String difficulty, int questionCount,
                          String status, String errorMessage, String coverImageUrl, Instant createdAt,
                          List<QuestionDto> questions) {

        /** Vue enseignant : tout, y compris les bonnes réponses et les explications. */
        public static QuizDto full(Quiz q) { return of(q, true, true); }

        /** Vue étudiant : les questions SANS les bonnes réponses ni les explications. */
        public static QuizDto forStudent(Quiz q) { return of(q, true, false); }

        /** Vue liste : sans les questions. */
        public static QuizDto summary(Quiz q) { return of(q, false, false); }

        private static QuizDto of(Quiz q, boolean withQuestions, boolean withSolutions) {
            List<QuestionDto> questions = !withQuestions ? List.of() : q.getQuestions().stream()
                    .map(qu -> new QuestionDto(qu.getId(), qu.getPosition(), qu.getText(),
                            withSolutions ? qu.getExplanation() : null,
                            qu.getAnswers().stream()
                                    .map(a -> new AnswerDto(a.getId(), a.getText(),
                                            withSolutions ? a.isCorrect() : null))
                                    .toList()))
                    .toList();
            return new QuizDto(q.getId(), q.getTitle(), q.getCourseId(), q.getDifficulty(),
                    q.getQuestionCount(), q.getStatus().name(), q.getErrorMessage(),
                    q.getCoverImageUrl(), q.getCreatedAt(), questions);
        }
    }
}