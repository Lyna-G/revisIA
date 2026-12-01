package com.revisia.quiz_service.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Une tentative = un étudiant qui a passé un quiz
@Entity
public class Attempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id")
    private Quiz quiz;

    private Long studentId;
    private String studentName;
    private int score;      // nombre de bonnes réponses
    private int total;      // nombre de questions
    private Instant createdAt = Instant.now();

    @ElementCollection
    @CollectionTable(name = "attempt_answer", joinColumns = @JoinColumn(name = "attempt_id"))
    private List<AttemptAnswer> answers = new ArrayList<>();

    public Long getId() { return id; }
    public Quiz getQuiz() { return quiz; }
    public void setQuiz(Quiz quiz) { this.quiz = quiz; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }
    public Instant getCreatedAt() { return createdAt; }
    public List<AttemptAnswer> getAnswers() { return answers; }
}
