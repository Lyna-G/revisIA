import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { QuizApi } from '../../core/quiz-api.service';
import { AttemptResult, Quiz } from '../../core/models';

@Component({
  selector: 'app-quiz-play',
  imports: [RouterLink],
  templateUrl: './quiz-play.html',
  styleUrl: './quiz-play.scss'
})
export class QuizPlay {
  private api = inject(QuizApi);
  private route = inject(ActivatedRoute);

  readonly letters = ['A', 'B', 'C', 'D', 'E', 'F'];

  quiz = signal<Quiz | null>(null);
  choices = signal<Record<number, number>>({});
  result = signal<AttemptResult | null>(null);
  submitting = signal(false);
  error = signal('');

  explanations = signal<Record<number, string>>({});
  streaming = signal<number | null>(null);

  answeredCount = computed(() => Object.keys(this.choices()).length);
  total = computed(() => this.quiz()?.questions.length ?? 0);
  allAnswered = computed(() => this.total() > 0 && this.answeredCount() === this.total());
  progress = computed(() => this.total() ? Math.round(this.answeredCount() * 100 / this.total()) : 0);

  constructor() {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.api.get(id).subscribe({
      next: quiz => this.quiz.set(quiz),
      error: () => this.error.set('Quiz introuvable')
    });
  }

  choose(questionId: number, answerId: number): void {
    if (this.result()) return;
    this.choices.update(c => ({ ...c, [questionId]: answerId }));
  }

  submit(): void {
    const quiz = this.quiz()!;
    const answers = Object.entries(this.choices())
      .map(([questionId, answerId]) => ({ questionId: Number(questionId), answerId }));

    this.submitting.set(true);
    this.api.submitAttempt(quiz.id, answers).subscribe({
      next: result => {
        this.result.set(result);
        this.submitting.set(false);
        window.scrollTo({ top: 0, behavior: 'smooth' });
      },
      error: () => {
        this.error.set("Erreur lors de l'envoi");
        this.submitting.set(false);
      }
    });
  }

  async explain(questionId: number): Promise<void> {
    const attemptId = this.result()!.id;
    this.explanations.update(e => ({ ...e, [questionId]: '' }));
    this.streaming.set(questionId);
    try {
      await this.api.explain(attemptId, questionId, text =>
        this.explanations.update(e => ({ ...e, [questionId]: (e[questionId] ?? '') + text }))
      );
    } catch {
      this.explanations.update(e => ({ ...e, [questionId]: "L'IA n'a pas pu répondre. Réessaie dans un instant." }));
    } finally {
      this.streaming.set(null);
    }
  }
}