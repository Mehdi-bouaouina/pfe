import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../../../core/services/auth.service';
import { UserService } from '../../../../core/services/user.service';
import { SidebarComponent } from '../../../../shared/components/sidebar/sidebar';

type ToastType = 'success' | 'error';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule, SidebarComponent],
  templateUrl: './login.html',
  styleUrls: ['./login.css'],
})
export class LoginComponent implements OnInit {
  email = '';
  password = '';
  showPassword = false;
  loading = false;

  emailError = '';
  passwordError = '';
  globalError = '';

  toastMessage = '';
  toastType: ToastType = 'success';
  showToast = false;
  private toastTimeout: ReturnType<typeof setTimeout> | null = null;

  constructor(
    private authService: AuthService,
    private userService: UserService,
    private router: Router,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {}

  togglePassword(): void {
    this.showPassword = !this.showPassword;
  }

  clearErrors(type?: 'email' | 'password'): void {
    this.globalError = '';

    if (!type || type === 'email') this.emailError = '';
    if (!type || type === 'password') this.passwordError = '';
  }

  private resetAllErrors(): void {
    this.emailError = '';
    this.passwordError = '';
    this.globalError = '';
  }

  private extractNameFromEmail(email: string): string {
    const beforeAt = email.split('@')[0] || '';
    const firstPart = beforeAt.split('.')[0] || '';
    return firstPart || 'user';
  }

  private showToastMessage(message: string, type: ToastType): void {
    if (this.toastTimeout) clearTimeout(this.toastTimeout);

    this.toastMessage = message;
    this.toastType = type;
    this.showToast = true;
    this.cdr.detectChanges();

    this.toastTimeout = setTimeout(() => {
      this.showToast = false;
      this.cdr.detectChanges();
    }, 3000);
  }

  closeToast(): void {
    this.showToast = false;

    if (this.toastTimeout) {
      clearTimeout(this.toastTimeout);
      this.toastTimeout = null;
    }
  }

  private handleLoginError(err: any): void {
    const backendMessage =
      err?.error?.message || err?.error?.error || err?.error || err?.message || '';

    const status = err?.status;
    const normalizedMessage = String(backendMessage).toLowerCase();

    this.resetAllErrors();

    if (
      normalizedMessage.includes('user not found') ||
      normalizedMessage.includes('email not found') ||
      normalizedMessage.includes('account not found') ||
      status === 404
    ) {
      this.emailError = 'This email is not linked to any account.';
      this.showToastMessage('Email not found.', 'error');
      return;
    }

    if (
      normalizedMessage.includes('invalid password') ||
      normalizedMessage.includes('wrong password') ||
      normalizedMessage.includes('incorrect password') ||
      normalizedMessage.includes('bad credentials') ||
      status === 401
    ) {
      this.passwordError = 'The password you entered is incorrect.';
      this.showToastMessage('Incorrect password.', 'error');
      return;
    }

    if (status === 403) {
      this.globalError = 'Access denied by server.';
      this.showToastMessage('Access denied by server.', 'error');
      return;
    }

    this.globalError = 'Invalid email or password.';
    this.showToastMessage('Login failed. Please try again.', 'error');
  }

  onSubmit(f: NgForm): void {
    this.resetAllErrors();

    if (f.invalid) {
      f.control.markAllAsTouched();
      this.showToastMessage('Please fill in the required fields correctly.', 'error');
      return;
    }

    const cleanEmail = this.email.trim().toLowerCase();
    this.loading = true;

    this.authService.login(cleanEmail, this.password).subscribe({
      next: (response) => {
        this.authService.saveToken(response.token);
        this.authService.saveRole(response.role);
        this.authService.saveEmail(cleanEmail);

        this.userService.getMyProfile().subscribe({
          next: (user) => {
            this.loading = false;

            this.authService.saveName(user.displayName || this.extractNameFromEmail(cleanEmail));

            if (user.profileImageUrl) {
              this.authService.saveProfileImageUrl('http://localhost:8200' + user.profileImageUrl);
            } else {
              localStorage.removeItem('profileImageUrl');
            }

            window.dispatchEvent(new Event('user-profile-updated'));
            this.showToastMessage('Login successful.', 'success');

            setTimeout(() => {
              if (response.mustChangePassword) {
                this.router.navigate(['/auth/change-password']);
              } else {
                this.router.navigate(['/dashboard']);
              }
            }, 900);
          },

          error: () => {
            this.loading = false;

            this.authService.saveName(this.extractNameFromEmail(cleanEmail));
            localStorage.removeItem('profileImageUrl');

            this.showToastMessage('Login successful.', 'success');

            setTimeout(() => {
              if (response.mustChangePassword) {
                this.router.navigate(['/auth/change-password']);
              } else {
                this.router.navigate(['/dashboard']);
              }
            }, 900);
          },
        });
      },

      error: (err) => {
        console.log('LOGIN ERROR => ', err);
        this.loading = false;
        this.handleLoginError(err);
        this.cdr.detectChanges();
      },
    });
  }
}
