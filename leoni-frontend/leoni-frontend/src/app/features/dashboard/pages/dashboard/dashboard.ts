import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { UserService } from '../../../../core/services/user.service';
import { AuthService } from '../../../../core/services/auth.service';
import { User } from '../../../../shared/models/user.model';
@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './dashboard.html',
  styleUrls: ['./dashboard.css'],
})
export class DashboardComponent implements OnInit {
  role = '';

  users: User[] = [];
  loadingUsers = false;
  usersError = '';

  adminCount = 0;
  metalsUserCount = 0;
  sustainabilityUserCount = 0;
  multisourcingUserCount = 0;

  constructor(
    private userService: UserService,
    private authService: AuthService,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.role = (this.authService.getRole() || localStorage.getItem('role') || '').toUpperCase();

    if (this.isAdmin) {
      this.loadUsers();
    }
  }

  get isAdmin(): boolean {
    return this.role === 'ADMIN';
  }

  get isMetalsUser(): boolean {
    return this.role === 'METALS_USER';
  }

  get isMultisourcingUser(): boolean {
    return this.role === 'MULTISOURCING_USER';
  }

  get isSustainabilityUser(): boolean {
    return this.role === 'SUSTAINABILITY_USER';
  }

  loadUsers(): void {
    this.loadingUsers = true;
    this.usersError = '';

    this.userService.getUsers().subscribe({
      next: (data) => {
        this.users = data || [];

        this.adminCount = this.users.filter((u) => u.role === 'ADMIN').length;
        this.metalsUserCount = this.users.filter((u) => u.role === 'METALS_USER').length;
        this.sustainabilityUserCount = this.users.filter(
          (u) => u.role === 'SUSTAINABILITY_USER',
        ).length;
        this.multisourcingUserCount = this.users.filter(
          (u) => u.role === 'MULTISOURCING_USER',
        ).length;

        this.loadingUsers = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.usersError = 'Failed to load users.';
        this.loadingUsers = false;
        this.cdr.detectChanges();
      },
    });
  }

  deleteUser(id: number): void {
    if (!this.isAdmin) return;

    const confirmed = window.confirm('Are you sure you want to delete this user?');
    if (!confirmed) return;

    this.userService.deleteUser(id).subscribe({
      next: () => {
        this.users = this.users.filter((user) => user.id !== id);
        this.loadUsers();
      },
      error: () => {
        alert('Failed to delete user.');
      },
    });
  }
}
