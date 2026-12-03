import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/auth.guard';
import { Login } from './pages/login/login';
import { QuizList } from './pages/quiz-list/quiz-list';
import { QuizPlay } from './pages/quiz-play/quiz-play';
import { Teacher } from './pages/teacher/teacher';
import { QuizEditor } from './pages/quiz-editor/quiz-editor';
import { Dashboard } from './pages/dashboard/dashboard';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'quizzes', component: QuizList, canActivate: [authGuard] },
  { path: 'quizzes/:id', component: QuizPlay, canActivate: [roleGuard('STUDENT')] },
  { path: 'teacher', component: Teacher, canActivate: [roleGuard('TEACHER')] },
  { path: 'teacher/quizzes/:id', component: QuizEditor, canActivate: [roleGuard('TEACHER')] },
  { path: 'teacher/dashboard', component: Dashboard, canActivate: [roleGuard('TEACHER')] },
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  { path: '**', redirectTo: 'login' }
];