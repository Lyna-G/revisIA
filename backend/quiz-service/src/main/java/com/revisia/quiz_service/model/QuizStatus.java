package com.revisia.quiz_service.model;

// Cycle de vie d'un quiz : l'IA propose (DRAFT), l'enseignant décide (PUBLISHED)
public enum QuizStatus { GENERATING, DRAFT, PUBLISHED, FAILED }