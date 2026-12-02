import { Component } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { UserService } from '../../../../core/services/user.service';

@Component({
  selector: 'app-create-user',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './create-user.html',
  styleUrl: './create-user.css',
})
export class CreateUserComponent {
  showPassword = false;
  loading = false;
  successMsg = '';
  errorMsg = '';

  formData = {
    email: '',
    tempPassword: '',
    role: 'METALS_USER',
  };

  readonly availableRoles = ['ADMIN', 'METALS_USER', 'SUSTAINABILITY_USER', 'MULTISOURCING_USER'];

  private readonly leoniEmailRegex = /^[A-Za-z0-9._%+-]+@leoni\.com$/;

  constructor(private userService: UserService) {}

  onSubmit(form: NgForm): void {
    this.successMsg = '';
    this.errorMsg = '';

    if (form.invalid) {
      form.control.markAllAsTouched();
      return;
    }

    if (!this.leoniEmailRegex.test(this.formData.email)) {
      this.errorMsg = 'Email must end with @leoni.com only.';
      return;
    }

    if (!this.availableRoles.includes(this.formData.role)) {
      this.errorMsg = 'Invalid role selected.';
      return;
    }

    this.loading = true;

    this.userService.createUser(this.formData).subscribe({
      next: (response: string) => {
        this.successMsg = response || 'User successfully created.';
        this.loading = false;

        form.resetForm({
          email: '',
          tempPassword: '',
          role: 'METALS_USER',
        });
      },
      error: (err: HttpErrorResponse) => {
        this.loading = false;

        if (err.status === 403) {
          this.errorMsg = 'Access denied. Only ADMIN can create users.';
        } else if (err.status === 401) {
          this.errorMsg = 'You are not authenticated. Please login again.';
        } else if (typeof err.error === 'string') {
          this.errorMsg = err.error;
        } else {
          this.errorMsg = err.error?.message || 'Error creating user.';
        }
      },
    });
  }

  goBack(): void {
    window.history.back();
  }
}
