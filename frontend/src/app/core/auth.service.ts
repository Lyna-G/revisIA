import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { AuthResponse } from './models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);
  private readonly KEY = 'revisia_user';

  /** L'utilisateur connecté (signal : l'affichage se met à jour tout seul) */
  readonly user = signal<AuthResponse | null>(this.load());
  readonly isLoggedIn = computed(() => this.user() !== null);
  readonly isTeacher = computed(() => this.user()?.role === 'TEACHER');

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/auth/login', { email, password }).pipe(
      tap(user => {
        localStorage.setItem(this.KEY, JSON.stringify(user));   // reste connecté après F5
        this.user.set(user);
      })
    );
  }

  logout(): void {
    localStorage.removeItem(this.KEY);
    this.user.set(null);
    this.router.navigate(['/login']);
  }

  token(): string | null {
    return this.user()?.token ?? null;
  }

  /** Page d'accueil selon le rôle (l'espace prof viendra à l'étape suivante) */
    homeUrl(): string {
    return this.isTeacher() ? '/teacher' : '/quizzes';
  }

  private load(): AuthResponse | null {
    try {
      const raw = localStorage.getItem(this.KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }
}