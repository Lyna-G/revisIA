package com.revisia.quiz_service.graphql;

import java.util.List;

// Les types Java qui correspondent aux types du schéma GraphQL (mêmes noms de champs)
public class DashboardTypes {

    public record TeacherDashboard(int totalQuizzes, int publishedQuizzes, int totalAttempts,
                                   double averagePercent, List<QuizStats> quizzes) {}

    public record QuizStats(Long quizId, String title, String status, String coverImageUrl,
                            int attemptCount, double averagePercent, int bestPercent) {}

    public record MissedQuestion(Long questionId, int position, String text,
                                 int missCount, double missRate) {}

    public record AttemptInfo(String studentName, int score, int total, int percent, String createdAt) {}
}