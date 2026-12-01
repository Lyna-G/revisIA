import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { QuizApi } from '../../core/quiz-api.service';
import { AuthService } from '../../core/auth.service';
import { Quiz } from '../../core/models';

@Component({
  selector: 'app-quiz-list',
  imports: [DatePipe, RouterLink],
  templateUrl: './quiz-list.html',
  styleUrl: './quiz-list.scss'
})
export class QuizList {
  private api = inject(QuizApi);
  auth = inject(AuthService);

  quizzes = signal<Quiz[]>([]);
  loading = signal(true);

  constructor() {
    this.api.published().subscribe({
      next: quizzes => {
        this.quizzes.set(quizzes);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }
}