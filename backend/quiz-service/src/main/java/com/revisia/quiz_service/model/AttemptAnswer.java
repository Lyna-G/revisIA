package com.revisia.quiz_service.model;

import jakarta.persistence.Embeddable;

// Une réponse donnée par l'étudiant (stockée DANS la tentative, sans table propre à gérer)
@Embeddable
public class AttemptAnswer {

    private Long questionId;
    private Long answerId;
    private boolean correct;

    public AttemptAnswer() {}

    public AttemptAnswer(Long questionId, Long answerId, boolean correct) {
        this.questionId = questionId;
        this.answerId = answerId;
        this.correct = correct;
    }

    public Long getQuestionId() { return questionId; }
    public Long getAnswerId() { return answerId; }
    public boolean isCorrect() { return correct; }
}