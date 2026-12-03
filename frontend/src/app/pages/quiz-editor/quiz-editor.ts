import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { QuizApi } from '../../core/quiz-api.service';
import { Question, Quiz } from '../../core/models';

interface QuestionForm {
  text: string;
  explanation: string;
  answers: { text: string; correct: boolean }[];
}

@Component({
  selector: 'app-quiz-editor',
  imports: [FormsModule, RouterLink],
  templateUrl: './quiz-editor.html',
  styleUrl: './quiz-editor.scss'
})
export class QuizEditor {
  private api = inject(QuizApi);
  private route = inject(ActivatedRoute);
  readonly letters = ['A', 'B', 'C', 'D', 'E', 'F'];

  quiz = signal<Quiz | null>(null);
  editingId = signal<number | null>(null);   // question en cours de modification
  form: QuestionForm = { text: '', explanation: '', answers: [] };
  error = signal('');
  message = signal('');

  constructor() {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.api.get(id).subscribe(q => this.quiz.set(q));
  }

  isDraft(): boolean {
    return this.quiz()?.status === 'DRAFT';
  }

  // ----- modification -----
  edit(q: Question): void {
    this.error.set('');
    this.form = {
      text: q.text,
      explanation: q.explanation ?? '',
      answers: q.answers.map(a => ({ text: a.text, correct: !!a.correct }))   // copie : on ne touche pas l'original
    };
    this.editingId.set(q.id);
  }

  setCorrect(index: number): void {
    this.form.answers.forEach((a, i) => a.correct = i === index);   // une seule bonne réponse
  }

  cancel(): void {
    this.editingId.set(null);
  }

  save(questionId: number): void {
    if (this.form.answers.some(a => !a.text.trim()) || !this.form.text.trim())
      return this.error.set('Tous les champs doivent être remplis');

    this.api.updateQuestion(this.quiz()!.id, questionId, this.form).subscribe({
      next: quiz => {
        this.quiz.set(quiz);
        this.editingId.set(null);
        this.flash('✅ Question enregistrée');
      },
      error: err => this.error.set(err.status === 400 ? 'Il faut exactement une bonne réponse' : 'Erreur serveur')
    });
  }

  // ----- suppression -----
  remove(q: Question): void {
    if (!confirm(`Supprimer la question ${q.position} ?`)) return;
    this.api.deleteQuestion(this.quiz()!.id, q.id).subscribe(quiz => {
      this.quiz.set(quiz);
      this.flash(' Question supprimée');
    });
  }

  // ----- publication -----
  publish(): void {
    if (!confirm('Publier ce quiz ? Il sera visible par les étudiants et ne pourra plus être modifié.')) return;
    this.api.publish(this.quiz()!.id).subscribe({
      next: () => {
        this.quiz.update(q => ({ ...q!, status: 'PUBLISHED' }));
        this.flash(' Quiz publié ! Les étudiants peuvent le passer.');
      },
      error: () => this.error.set('Impossible de publier (quiz vide ?)')
    });
  }

  private flash(text: string): void {
    this.message.set(text);
    setTimeout(() => this.message.set(''), 4000);
  }
}