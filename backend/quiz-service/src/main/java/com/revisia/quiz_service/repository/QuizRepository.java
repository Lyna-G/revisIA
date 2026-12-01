package com.revisia.quiz_service.repository;

import com.revisia.quiz_service.model.Quiz;
import com.revisia.quiz_service.model.QuizStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    List<Quiz> findByTeacherIdOrderByCreatedAtDesc(Long teacherId);
    List<Quiz> findByStatusOrderByCreatedAtDesc(QuizStatus status);
}

