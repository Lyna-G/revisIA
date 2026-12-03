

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
export interface QuestionResult {
  questionId: number;
  position: number;
  questionText: string;
  chosenAnswerId: number | null;
  chosenAnswerText: string;
  correctAnswerId: number;
  correctAnswerText: string;
  correct: boolean;
  explanation: string | null;
}

export interface AttemptResult {
  id: number;
  quizId: number;
  quizTitle: string;
  score: number;
  total: number;
  percent: number;
  createdAt: string;
  details: QuestionResult[];
}
export interface Course {
  id: number;
  title: string;
  fileName: string;
  length: number;
  createdAt: string;
}
// ===== Types du tableau de bord (GraphQL) =====
export interface MissedQuestion {
  questionId: number;
  position: number;
  text: string;
  missCount: number;
  missRate: number;
}

export interface AttemptInfo {
  studentName: string;
  score: number;
  total: number;
  percent: number;
  createdAt: string;
}

export interface QuizStats {
  quizId: number;
  title: string;
  status: string;
  coverImageUrl: string;
  attemptCount: number;
  averagePercent: number;
  bestPercent: number;
  mostMissed: MissedQuestion[];
  recentAttempts: AttemptInfo[];
}

export interface TeacherDashboard {
  totalQuizzes: number;
  publishedQuizzes: number;
  totalAttempts: number;
  averagePercent: number;
  quizzes: QuizStats[];
}