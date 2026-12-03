import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { QuizApi } from '../../core/quiz-api.service';
import { TeacherDashboard } from '../../core/models';

@Component({
  selector: 'app-dashboard',
  imports: [DatePipe],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss'
})
export class Dashboard {
  private api = inject(QuizApi);

  data = signal<TeacherDashboard | null>(null);
  error = signal('');
  simulating = signal<number | null>(null);

  constructor() {
    this.load();
  }

  load(): void {
    this.api.dashboard().subscribe({
      next: d => this.data.set(d),
      error: () => this.error.set('Impossible de charger le tableau de bord.')
    });
  }

  simulate(quizId: number): void {
    this.simulating.set(quizId);
    this.api.simulate(quizId).subscribe({
      next: () => {
        this.simulating.set(null);
        this.load();
      },
      error: () => this.simulating.set(null)
    });
  }

  /** Couleur selon la note : rouge < 50 %, jaune < 70 %, vert sinon */
  color(percent: number): string {
    return percent < 50 ? 'var(--danger)' : percent < 70 ? 'var(--warning)' : 'var(--primary)';
  }

  initials(name: string): string {
    return name.split(' ').map(p => p[0]).join('').slice(0, 2).toUpperCase();
  }
}