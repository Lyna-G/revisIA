import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/auth.guard';
import { Login } from './pages/login/login';
import { QuizList } from './pages/quiz-list/quiz-list';
import { QuizPlay } from './pages/quiz-play/quiz-play';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'quizzes', component: QuizList, canActivate: [authGuard] },
  { path: 'quizzes/:id', component: QuizPlay, canActivate: [roleGuard('STUDENT')] },
  { path: '', redirectTo: 'quizzes', pathMatch: 'full' },
  { path: '**', redirectTo: 'quizzes' }
];