package com.revisia.quiz_service.service;

import com.revisia.quiz_service.client.AiClient;
import com.revisia.quiz_service.client.CourseClient;
import com.revisia.quiz_service.model.*;
import com.revisia.quiz_service.repository.QuizRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuizGenerationService {

    private final QuizRepository repo;
    private final CourseClient courseClient;
    private final AiClient aiClient;

    public QuizGenerationService(QuizRepository repo, CourseClient courseClient, AiClient aiClient) {
        this.repo = repo;
        this.courseClient = courseClient;
        this.aiClient = aiClient;
    }

    @Async          // s'exécute dans un AUTRE thread : l'appelant n'attend pas
    @Transactional
    public void generate(Long quizId, String token) {
        Quiz quiz = repo.findById(quizId).orElseThrow();
        try {
            // 1. Texte du cours (REST vers course-service)
            String text = courseClient.getCourseText(quiz.getCourseId(), token);

            // 2. Génération des questions (gRPC vers ai-service)
            var response = aiClient.generateQuiz(text, quiz.getQuestionCount(), quiz.getDifficulty());

            // 3. Conversion messages gRPC -> entités JPA
            int position = 1;
            for (var q : response.getQuestionsList()) {
                Question question = new Question();
                question.setPosition(position++);
                question.setText(q.getText());
                question.setExplanation(q.getExplanation());
                for (var a : q.getAnswersList()) {
                    Answer answer = new Answer();
                    answer.setText(a.getText());
                    answer.setCorrect(a.getCorrect());
                    question.addAnswer(answer);
                }
                quiz.addQuestion(question);
            }
            quiz.setStatus(QuizStatus.DRAFT);       // brouillon prêt à relire
        } catch (Exception e) {
            quiz.setStatus(QuizStatus.FAILED);
            quiz.setErrorMessage(e.getMessage());
        }
        repo.save(quiz);
    }
}
