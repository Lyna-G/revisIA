import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map } from 'rxjs';
import { AttemptResult, Course, Quiz, TeacherDashboard } from './models';
import { AuthService } from './auth.service';

@Injectable({ providedIn: 'root' })
export class QuizApi {
  private http = inject(HttpClient);
  private auth = inject(AuthService);

  // ===== ÉTUDIANT + ENSEIGNANT =====

  published() {
    return this.http.get<Quiz[]>('/api/quizzes/published');
  }

  get(id: number) {
    return this.http.get<Quiz>(`/api/quizzes/${id}`);
  }

  // ===== ENSEIGNANT =====

  myCourses() {
    return this.http.get<Course[]>('/api/courses/mine');
  }

  /** Upload du PDF (multipart/form-data) */
  uploadCourse(title: string, file: File) {
    const form = new FormData();
    form.append('title', title);
    form.append('file', file);
    return this.http.post<Course>('/api/courses', form);
  }

  generate(courseId: number, title: string, questionCount: number, difficulty: string) {
    return this.http.post<Quiz>('/api/quizzes/generate', { courseId, title, questionCount, difficulty });
  }

  myQuizzes() {
    return this.http.get<Quiz[]>('/api/quizzes/mine');
  }

  updateQuestion(quizId: number, questionId: number, body: {
    text: string; explanation: string; answers: { text: string; correct: boolean }[];
  }) {
    return this.http.put<Quiz>(`/api/quizzes/${quizId}/questions/${questionId}`, body);
  }

  deleteQuestion(quizId: number, questionId: number) {
    return this.http.delete<Quiz>(`/api/quizzes/${quizId}/questions/${questionId}`);
  }

  publish(quizId: number) {
    return this.http.post<Quiz>(`/api/quizzes/${quizId}/publish`, {});
  }

  /** Données de démo : 30 tentatives aléatoires */
  simulate(quizId: number) {
    return this.http.post<{ simulatedAttempts: number }>(`/api/quizzes/${quizId}/simulate`, {});
  }

  /** Tableau de bord : UNE requête GraphQL qui décrit exactement les champs voulus */
  dashboard() {
    const query = `
      query {
        dashboard {
          totalQuizzes
          publishedQuizzes
          totalAttempts
          averagePercent
          quizzes {
            quizId title status coverImageUrl
            attemptCount averagePercent bestPercent
            mostMissed(limit: 3) { questionId position text missCount missRate }
            recentAttempts(limit: 5) { studentName score total percent createdAt }
          }
        }
      }`;
    return this.http
      .post<{ data: { dashboard: TeacherDashboard } }>('/graphql', { query })
      .pipe(map(res => res.data.dashboard));
  }

  // ===== ÉTUDIANT =====

  /** L'étudiant envoie ses réponses -> note + correction */
  submitAttempt(quizId: number, answers: { questionId: number; answerId: number }[]) {
    return this.http.post<AttemptResult>('/api/attempts', { quizId, answers });
  }

  /**
   * Explication IA en streaming (Server-Sent Events).
   * On lit la réponse morceau par morceau et on appelle onChunk pour chaque texte reçu.
   */
  async explain(attemptId: number, questionId: number, onChunk: (text: string) => void): Promise<void> {
    const res = await fetch(`/api/attempts/${attemptId}/questions/${questionId}/explain`, {
      headers: {
        Authorization: `Bearer ${this.auth.token()}`,
        Accept: 'text/event-stream'
      }
    });
    if (!res.ok || !res.body) throw new Error('Erreur HTTP ' + res.status);

    const reader = res.body.getReader();
    const decoder = new TextDecoder();
    let buffer = '';

    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });

      // un événement SSE se termine par une ligne vide
      const events = buffer.split('\n\n');
      buffer = events.pop()!;               // le dernier est peut-être incomplet

      for (const event of events) {
        const lines = event.split('\n');
        const name = lines.find(l => l.startsWith('event:'))?.slice(6).trim();
        const data = lines.filter(l => l.startsWith('data:')).map(l => l.slice(5)).join('\n');
        if (name === 'chunk' && data) onChunk(JSON.parse(data).text);
      }
    }
  }
}