

export type Role = 'TEACHER' | 'STUDENT';
export type QuizStatus = 'GENERATING' | 'DRAFT' | 'PUBLISHED' | 'FAILED';

export interface User {
  id: number;
  fullName: string;
  email: string;
  role: Role;
  avatarUrl: string;
}

export interface AuthResponse extends User {
  token: string;
}

export interface Answer {
  id: number;
  text: string;
  correct: boolean | null;   // null dans la vue étudiant
}

export interface Question {
  id: number;
  position: number;
  text: string;
  explanation: string | null;
  answers: Answer[];
}

export interface Quiz {
  id: number;
  title: string;
  courseId: number;
  difficulty: string;
  questionCount: number;
  status: QuizStatus;
  errorMessage: string | null;
  coverImageUrl: string;
  createdAt: string;
  questions: Question[];
}