import { Component, DestroyRef, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { switchMap, of } from 'rxjs';
import { QuizApi } from '../../core/quiz-api.service';
import { Course, Quiz } from '../../core/models';
import { RouterLink } from '@angular/router';                              
@Component({
  selector: 'app-teacher',
  imports: [FormsModule, DatePipe, RouterLink],
  templateUrl: './teacher.html',
  styleUrl: './teacher.scss'
})
export class Teacher {
  private api = inject(QuizApi);

  // ----- formulaire -----
  title = '';
  courseId: number | null = null;   // null = nouveau PDF
  file: File | null = null;
  difficulty = 'MOYEN';
  questionCount = 5;
  sending = signal(false);
  formError = signal('');

  // ----- données -----
  courses = signal<Course[]>([]);
  quizzes = signal<Quiz[]>([]);
  toast = signal('');

  private timer = setInterval(() => this.poll(), 3000);

  constructor() {
    inject(DestroyRef).onDestroy(() => clearInterval(this.timer));  // stoppe le polling en quittant la page
    this.api.myCourses().subscribe(c => this.courses.set(c));
    this.loadQuizzes();
  }

  onFile(event: Event): void {
    this.file = (event.target as HTMLInputElement).files?.[0] ?? null;
  }

  generate(): void {
    this.formError.set('');
    if (!this.title.trim()) return this.formError.set('Donne un titre au quiz');
    if (this.courseId === null && !this.file) return this.formError.set('Choisis un PDF');
    if (this.questionCount < 5 || this.questionCount > 20) return this.formError.set('Entre 5 et 20 questions');

    // demande la permission d'afficher des notifications système (une seule fois)
    if ('Notification' in window && Notification.permission === 'default') Notification.requestPermission();

    this.sending.set(true);

    // 1. upload du PDF si besoin, sinon on réutilise le cours choisi
    const course$ = this.courseId !== null
      ? of({ id: this.courseId } as Course)
      : this.api.uploadCourse(this.title, this.file!);

    course$.pipe(
      // 2. lancement de la génération (réponse 202 immédiate)
      switchMap(course => this.api.generate(course.id, this.title, this.questionCount, this.difficulty))
    ).subscribe({
      next: quiz => {
        this.quizzes.update(list => [quiz, ...list]);
        this.notify(`⏳ Génération de « ${quiz.title} » lancée… vous serez prévenu(e).`);
        this.sending.set(false);
        this.title = '';
        this.file = null;
        this.api.myCourses().subscribe(c => this.courses.set(c));
      },
      error: () => {
        this.formError.set('Erreur pendant l’envoi (PDF valide ? services lancés ?)');
        this.sending.set(false);
      }
    });
  }

  /** Polling : on ne recharge QUE s'il reste un quiz en cours de génération */
  private poll(): void {
    if (this.quizzes().some(q => q.status === 'GENERATING')) this.loadQuizzes();
  }

  private loadQuizzes(): void {
    const before = this.quizzes();
    this.api.myQuizzes().subscribe(list => {
      // détecte les quiz qui viennent de passer de GENERATING à DRAFT / FAILED
      for (const q of list) {
        const old = before.find(b => b.id === q.id);
        if (old?.status === 'GENERATING' && q.status === 'DRAFT')
          this.notify(`🔔 Le brouillon « ${q.title} » est prêt à être relu !`, true);
        if (old?.status === 'GENERATING' && q.status === 'FAILED')
          this.notify(`⚠️ La génération de « ${q.title} » a échoué.`);
      }
      this.quizzes.set(list);
    });
  }

  private notify(message: string, system = false): void {
    this.toast.set(message);
    setTimeout(() => this.toast.set(''), 6000);
    if (system && 'Notification' in window && Notification.permission === 'granted')
      new Notification('RévisIA', { body: message });
  }

  statusLabel(status: string): string {
    return { GENERATING: '⏳ En génération', DRAFT: '📝 Brouillon', PUBLISHED: '✅ Publié', FAILED: '⚠️ Échec' }[status] ?? status;
  }
}