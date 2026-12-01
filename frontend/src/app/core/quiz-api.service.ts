import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Quiz } from './models';

/** Tous les appels REST liés aux quiz (on complètera au fur et à mesure) */
@Injectable({ providedIn: 'root' })
export class QuizApi {
  private http = inject(HttpClient);

  published() {
    return this.http.get<Quiz[]>('/api/quizzes/published');
  }

  get(id: number) {
    return this.http.get<Quiz>(`/api/quizzes/${id}`);
  }
}