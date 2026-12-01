package com.revisia.quiz_service.service;

import com.revisia.quiz_service.dto.QuizDtos.*;
import com.revisia.quiz_service.model.*;
import com.revisia.quiz_service.repository.QuizRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class QuizService {

    private final QuizRepository repo;
    private final QuizGenerationService generation;

    public QuizService(QuizRepository repo, QuizGenerationService generation) {
        this.repo = repo;
        this.generation = generation;
    }

    /** Crée le quiz, lance la génération en arrière-plan et rend la main IMMÉDIATEMENT. */
    public Quiz create(GenerateRequest r, Long teacherId, String token) {
        Quiz quiz = new Quiz();
        quiz.setTitle(r.title());
        quiz.setCourseId(r.courseId());
        quiz.setTeacherId(teacherId);
        quiz.setQuestionCount(r.questionCount());
        quiz.setDifficulty(r.difficulty());
        quiz.setStatus(QuizStatus.GENERATING);
        quiz.setCoverImageUrl("https://picsum.photos/seed/revisia" + System.nanoTime() + "/640/320");
        quiz = repo.save(quiz);

        generation.generate(quiz.getId(), token);   // asynchrone
        return quiz;
    }

    public List<Quiz> byTeacher(Long teacherId) { return repo.findByTeacherIdOrderByCreatedAtDesc(teacherId); }

    public List<Quiz> published() { return repo.findByStatusOrderByCreatedAtDesc(QuizStatus.PUBLISHED); }

    public Quiz get(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz introuvable"));
    }

    public void checkOwner(Quiz quiz, Long teacherId) {
        if (!quiz.getTeacherId().equals(teacherId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce quiz ne vous appartient pas");
    }

    /** Seul un BROUILLON peut être modifié : une fois publié, il est figé. */
    private Quiz editable(Long quizId, Long teacherId) {
        Quiz quiz = get(quizId);
        checkOwner(quiz, teacherId);
        if (quiz.getStatus() != QuizStatus.DRAFT)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Seul un brouillon peut être modifié");
        return quiz;
    }

    private Question findQuestion(Quiz quiz, Long questionId) {
        return quiz.getQuestions().stream().filter(q -> q.getId().equals(questionId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Question introuvable"));
    }

    /** L'enseignant corrige une question proposée par l'IA. */
    @Transactional
    public Quiz updateQuestion(Long quizId, Long questionId, QuestionUpdate u, Long teacherId) {
        Quiz quiz = editable(quizId, teacherId);
        if (u.answers().stream().filter(AnswerUpdate::correct).count() != 1)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Il faut exactement une bonne réponse");

        Question question = findQuestion(quiz, questionId);
        question.setText(u.text());
        question.setExplanation(u.explanation());
        question.getAnswers().clear();
        for (AnswerUpdate a : u.answers()) {
            Answer answer = new Answer();
            answer.setText(a.text());
            answer.setCorrect(a.correct());
            question.addAnswer(answer);
        }
        return quiz;
    }

    /** L'enseignant supprime une question proposée par l'IA. */
    @Transactional
    public Quiz deleteQuestion(Long quizId, Long questionId, Long teacherId) {
        Quiz quiz = editable(quizId, teacherId);
        quiz.getQuestions().remove(findQuestion(quiz, questionId));
        int position = 1;
        for (Question q : quiz.getQuestions()) q.setPosition(position++);
        return quiz;
    }

    /** Publication : le quiz devient visible pour les étudiants. */
    @Transactional
    public Quiz publish(Long quizId, Long teacherId) {
        Quiz quiz = editable(quizId, teacherId);
        if (quiz.getQuestions().isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de publier un quiz vide");
        quiz.setStatus(QuizStatus.PUBLISHED);
        return quiz;
    }
}