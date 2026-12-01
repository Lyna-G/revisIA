package com.revisia.quiz_service.service;

import com.revisia.quiz_service.dto.AttemptDtos.*;
import com.revisia.quiz_service.model.*;
import com.revisia.quiz_service.repository.AttemptRepository;
import com.revisia.quiz_service.repository.QuizRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AttemptService {

    private final QuizRepository quizRepo;
    private final AttemptRepository attemptRepo;

    public AttemptService(QuizRepository quizRepo, AttemptRepository attemptRepo) {
        this.quizRepo = quizRepo;
        this.attemptRepo = attemptRepo;
    }

    /** Correction automatique : la note est calculée côté SERVEUR (l'étudiant ne peut pas tricher). */
    @Transactional
    public AttemptResult submit(SubmitRequest req, Long studentId, String studentName) {
        Quiz quiz = quizRepo.findById(req.quizId())
                .filter(q -> q.getStatus() == QuizStatus.PUBLISHED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz introuvable"));

        // questionId -> answerId choisi
        Map<Long, Long> chosen = new HashMap<>();
        for (AnswerChoice c : req.answers()) chosen.put(c.questionId(), c.answerId());

        Attempt attempt = new Attempt();
        attempt.setQuiz(quiz);
        attempt.setStudentId(studentId);
        attempt.setStudentName(studentName);

        int score = 0;
        for (Question q : quiz.getQuestions()) {
            Long answerId = chosen.get(q.getId());
            boolean correct = answerId != null && q.getAnswers().stream()
                    .anyMatch(a -> a.getId().equals(answerId) && a.isCorrect());
            if (correct) score++;

            AttemptAnswer aa = new AttemptAnswer();
            aa.setQuestionId(q.getId());
            aa.setAnswerId(answerId);
            aa.setCorrect(correct);
            attempt.getAnswers().add(aa);
        }
        attempt.setScore(score);
        attempt.setTotal(quiz.getQuestions().size());

        return toResult(attemptRepo.save(attempt));
    }

    @Transactional(readOnly = true)
    public AttemptResult get(Long attemptId, Long studentId) {
        return toResult(ownAttempt(attemptId, studentId));
    }

    @Transactional(readOnly = true)
    public List<AttemptSummary> mine(Long studentId) {
        return attemptRepo.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
                .map(a -> new AttemptSummary(a.getId(), a.getQuiz().getId(), a.getQuiz().getTitle(),
                        a.getScore(), a.getTotal(), a.getCreatedAt()))
                .toList();
    }

    /** Prépare les textes pour l'IA (lus en base AVANT de lancer le streaming). */
    @Transactional(readOnly = true)
    public ExplainContext explainContext(Long attemptId, Long questionId, Long studentId) {
        QuestionResult r = toResult(ownAttempt(attemptId, studentId)).details().stream()
                .filter(d -> d.questionId().equals(questionId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Question introuvable"));
        return new ExplainContext(r.questionText(), r.correctAnswerText(), r.chosenAnswerText());
    }

    // ---------- outils ----------

    private Attempt ownAttempt(Long attemptId, Long studentId) {
        Attempt a = attemptRepo.findById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tentative introuvable"));
        if (!a.getStudentId().equals(studentId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette tentative ne vous appartient pas");
        return a;
    }

    private AttemptResult toResult(Attempt attempt) {
        Quiz quiz = attempt.getQuiz();
        Map<Long, AttemptAnswer> byQuestion = attempt.getAnswers().stream()
                .collect(Collectors.toMap(AttemptAnswer::getQuestionId, aa -> aa, (x, y) -> y));

        List<QuestionResult> details = new ArrayList<>();
        for (Question q : quiz.getQuestions()) {
            AttemptAnswer aa = byQuestion.get(q.getId());
            Long chosenId = aa == null ? null : aa.getAnswerId();

            Answer good = q.getAnswers().stream().filter(Answer::isCorrect).findFirst().orElse(null);
            String chosenText = q.getAnswers().stream()
                    .filter(a -> a.getId().equals(chosenId)).map(Answer::getText)
                    .findFirst().orElse("(pas de réponse)");

            details.add(new QuestionResult(q.getId(), q.getPosition(), q.getText(),
                    chosenId, chosenText,
                    good == null ? null : good.getId(), good == null ? null : good.getText(),
                    aa != null && aa.isCorrect(), q.getExplanation()));
        }
        int percent = attempt.getTotal() == 0 ? 0 : attempt.getScore() * 100 / attempt.getTotal();
        return new AttemptResult(attempt.getId(), quiz.getId(), quiz.getTitle(),
                attempt.getScore(), attempt.getTotal(), percent, attempt.getCreatedAt(), details);
    }
}