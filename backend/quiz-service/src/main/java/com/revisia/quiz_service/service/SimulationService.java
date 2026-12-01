package com.revisia.quiz_service.service;

import com.revisia.quiz_service.client.UserClient;
import com.revisia.quiz_service.client.UserClient.StudentDto;
import com.revisia.quiz_service.model.*;
import com.revisia.quiz_service.repository.AttemptRepository;
import com.revisia.quiz_service.repository.QuizRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

// Génère des tentatives aléatoires mais réalistes pour remplir le tableau de bord
@Service
public class SimulationService {

    private final QuizRepository quizRepo;
    private final AttemptRepository attemptRepo;
    private final UserClient userClient;
    private final Random random = new Random();

    public SimulationService(QuizRepository quizRepo, AttemptRepository attemptRepo, UserClient userClient) {
        this.quizRepo = quizRepo;
        this.attemptRepo = attemptRepo;
        this.userClient = userClient;
    }

    @Transactional
    public int simulate(Long quizId, Long teacherId, String token) {
        Quiz quiz = quizRepo.findById(quizId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz introuvable"));
        if (!quiz.getTeacherId().equals(teacherId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce quiz ne vous appartient pas");
        if (quiz.getStatus() != QuizStatus.PUBLISHED)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le quiz doit être publié");

        List<StudentDto> students = userClient.students(token);

        // chaque question a une "facilité" aléatoire : certaines seront souvent ratées
        Map<Long, Double> ease = new HashMap<>();
        for (Question q : quiz.getQuestions()) ease.put(q.getId(), 0.4 + random.nextDouble() * 0.7);

        for (StudentDto s : students) {
            double level = 0.4 + random.nextDouble() * 0.6;   // niveau de l'étudiant entre 40% et 100%

            Attempt attempt = new Attempt();
            attempt.setQuiz(quiz);
            attempt.setStudentId(s.id());
            attempt.setStudentName(s.fullName());

            int score = 0;
            for (Question q : quiz.getQuestions()) {
                Answer chosen = pickAnswer(q, random.nextDouble() < level * ease.get(q.getId()));
                if (chosen.isCorrect()) score++;
                attempt.getAnswers().add(new AttemptAnswer(q.getId(), chosen.getId(), chosen.isCorrect()));
            }
            attempt.setScore(score);
            attempt.setTotal(quiz.getQuestions().size());
            attemptRepo.save(attempt);
        }
        return students.size();
    }

    /** Renvoie la bonne réponse, ou une mauvaise réponse au hasard. */
    private Answer pickAnswer(Question q, boolean answersCorrectly) {
        List<Answer> pool = q.getAnswers().stream()
                .filter(a -> a.isCorrect() == answersCorrectly).toList();
        if (pool.isEmpty()) pool = q.getAnswers();
        return pool.get(random.nextInt(pool.size()));
    }
}