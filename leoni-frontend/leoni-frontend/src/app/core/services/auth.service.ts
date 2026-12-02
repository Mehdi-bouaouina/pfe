import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface LoginResponse {
  token: string;
  mustChangePassword: boolean;
  role: string;
}

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly apiUrl = 'http://localhost:8200/api/auth';

  constructor(private http: HttpClient) {}

  login(email: string, password: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.apiUrl}/login`, {
      email,
      password,
    });
  }

  changePassword(newPassword: string): Observable<string> {
    return this.http.post(
      `${this.apiUrl}/change-password`,
      { newPassword },
      { responseType: 'text' },
    );
  }

  saveToken(token: string): void {
    localStorage.setItem('token', token);
  }

  getToken(): string | null {
    return localStorage.getItem('token');
  }

  saveRole(role: string): void {
    localStorage.setItem('role', role);
  }

  getRole(): string | null {
    return localStorage.getItem('role');
  }

  saveEmail(email: string): void {
    localStorage.setItem('email', email);
  }

  getEmail(): string | null {
    return localStorage.getItem('email');
  }

  saveName(name: string): void {
    localStorage.setItem('name', name);
  }

  getName(): string | null {
    return localStorage.getItem('name');
  }

  saveProfileImageUrl(url: string): void {
    localStorage.setItem('profileImageUrl', url);
  }

  getProfileImageUrl(): string | null {
    return localStorage.getItem('profileImageUrl');
  }

  isLoggedIn(): boolean {
    const token = localStorage.getItem('token');
    return !!token && token !== 'null' && token !== 'undefined';
  }

  logout(): void {
    localStorage.clear();
  }
}
