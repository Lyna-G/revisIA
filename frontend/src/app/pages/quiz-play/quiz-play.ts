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

  quiz = signal<Quiz | null>(null);
  /** questionId -> answerId choisi */
  choices = signal<Record<number, number>>({});
  result = signal<AttemptResult | null>(null);
  submitting = signal(false);
  error = signal('');

  /** questionId -> texte de l'explication IA (se remplit mot par mot) */
  explanations = signal<Record<number, string>>({});
  streaming = signal<number | null>(null);

  answeredCount = computed(() => Object.keys(this.choices()).length);
  allAnswered = computed(() => this.answeredCount() === (this.quiz()?.questions.length ?? -1));

  constructor() {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.api.get(id).subscribe({
      next: quiz => this.quiz.set(quiz),
      error: () => this.error.set('Quiz introuvable')
    });
  }

  choose(questionId: number, answerId: number): void {
    if (this.result()) return;   // après correction, on ne change plus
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
        // chaque morceau est ajouté au texte déjà affiché
        this.explanations.update(e => ({ ...e, [questionId]: (e[questionId] ?? '') + text }))
      );
    } catch {
      this.explanations.update(e => ({ ...e, [questionId]: "⚠️ L'IA n'a pas pu répondre." }));
    } finally {
      this.streaming.set(null);
    }
  }
}