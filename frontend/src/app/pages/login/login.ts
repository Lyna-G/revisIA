import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  templateUrl: './login.html',
  styleUrl: './login.scss'
})
export class Login {
  private auth = inject(AuthService);
  private router = inject(Router);
    constructor() {
  
    if (this.auth.isLoggedIn()) this.router.navigateByUrl(this.auth.homeUrl());
  }

  email = '';
  password = '';
  loading = signal(false);
  error = signal('');
 
  submit(): void {
    this.loading.set(true);
    this.error.set('');
    this.auth.login(this.email, this.password).subscribe({
      next: () => this.router.navigateByUrl(this.auth.homeUrl()),
      error: () => {
        this.error.set('Email ou mot de passe incorrect');
        this.loading.set(false);
      }
    });
  }

  /** Boutons de démo : remplissent les champs */
  fill(email: string): void {
    this.email = email;
    this.password = 'password';
  }
}