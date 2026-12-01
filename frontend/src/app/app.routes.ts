import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { Login } from './pages/login/login';
import { QuizList } from './pages/quiz-list/quiz-list';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'quizzes', component: QuizList, canActivate: [authGuard] },
  { path: '', redirectTo: 'quizzes', pathMatch: 'full' },
  { path: '**', redirectTo: 'quizzes' }
];