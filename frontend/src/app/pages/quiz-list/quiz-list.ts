import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { QuizApi } from '../../core/quiz-api.service';
import { AuthService } from '../../core/auth.service';
import { Quiz } from '../../core/models';

@Component({
  selector: 'app-quiz-list',
  imports: [RouterLink],
  templateUrl: './quiz-list.html',
  styleUrl: './quiz-list.scss'
})
export class QuizList {
  private api = inject(QuizApi);
  auth = inject(AuthService);

  quizzes = signal<Quiz[]>([]);
  loading = signal(true);

  /** Filtre par difficulté ('' = tous) */
  filter = signal('');
  readonly filters = [
    { value: '', label: 'Tous' },
    { value: 'FACILE', label: 'Facile' },
    { value: 'MOYEN', label: 'Moyen' },
    { value: 'DIFFICILE', label: 'Difficile' }
  ];

  /** Recalculé automatiquement quand la liste OU le filtre change */
  filtered = computed(() => {
    const f = this.filter();
    return f ? this.quizzes().filter(q => q.difficulty === f) : this.quizzes();
  });

  firstName = computed(() => this.auth.user()?.fullName.split(' ')[0] ?? '');

  constructor() {
    this.api.published().subscribe({
      next: quizzes => {
        this.quizzes.set(quizzes);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  difficultyClass(d: string): string {
    return d === 'FACILE' ? 'easy' : d === 'DIFFICILE' ? 'hard' : 'medium';
  }
}