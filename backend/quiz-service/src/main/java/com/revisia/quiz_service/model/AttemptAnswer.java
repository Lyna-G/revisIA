package com.revisia.quiz_service.model;

import jakarta.persistence.Embeddable;

// Une réponse donnée par l'étudiant à une question (stockée dans la table attempt_answer)
@Embeddable
public class AttemptAnswer {

    private Long questionId;
    private Long answerId;      // null si l'étudiant n'a pas répondu
    private boolean correct;

    public AttemptAnswer() { }  // obligatoire pour JPA

    public AttemptAnswer(Long questionId, Long answerId, boolean correct) {
        this.questionId = questionId;
        this.answerId = answerId;
        this.correct = correct;
    }

    public Long getQuestionId() { return questionId; }
    public void setQuestionId(Long questionId) { this.questionId = questionId; }

    public Long getAnswerId() { return answerId; }
    public void setAnswerId(Long answerId) { this.answerId = answerId; }

    public boolean isCorrect() { return correct; }
    public void setCorrect(boolean correct) { this.correct = correct; }
}