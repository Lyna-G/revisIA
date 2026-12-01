import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { QuizApi } from '../../core/quiz-api.service';
import { Quiz } from '../../core/models';

@Component({
  selector: 'app-quiz-list',
  imports: [DatePipe],
  templateUrl: './quiz-list.html',
  styleUrl: './quiz-list.scss'
})
export class QuizList {
  private api = inject(QuizApi);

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
