import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { User } from '../../shared/models/user.model';

export interface CreateUserRequest {
  email: string;
  tempPassword: string;
  role: string;
}

export interface UpdateProfileRequest {
  displayName: string;
}

@Injectable({
  providedIn: 'root',
})
export class UserService {
  private adminApiUrl = 'http://localhost:8200/api/auth/admin/create-user';
  private usersApiUrl = 'http://localhost:8200/api/users';

  constructor(private http: HttpClient) {}

  createUser(data: CreateUserRequest): Observable<string> {
    return this.http.post(this.adminApiUrl, data, {
      responseType: 'text',
    });
  }

  getUsers(): Observable<User[]> {
    return this.http.get<User[]>(this.usersApiUrl);
  }

  getMyProfile(): Observable<User> {
    return this.http.get<User>(`${this.usersApiUrl}/me`);
  }

  updateMyProfile(data: UpdateProfileRequest): Observable<User> {
    return this.http.put<User>(`${this.usersApiUrl}/me`, data);
  }

  uploadMyAvatar(file: File): Observable<User> {
    const formData = new FormData();
    formData.append('file', file);

    return this.http.post<User>(`${this.usersApiUrl}/me/avatar`, formData);
  }

  deleteUser(id: number): Observable<string> {
    return this.http.delete(`${this.usersApiUrl}/${id}`, {
      responseType: 'text',
    });
  }
}
