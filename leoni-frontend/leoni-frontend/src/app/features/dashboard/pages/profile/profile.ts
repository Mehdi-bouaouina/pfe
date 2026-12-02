import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnDestroy, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../../../core/services/auth.service';
import { UserService } from '../../../../core/services/user.service';

type ToastType = 'success' | 'error';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './profile.html',
  styleUrls: ['./profile.css'],
})
export class ProfileComponent implements OnInit, OnDestroy {
  role = 'USER';
  email = '';
  name = '';
  previewImage: string | null = null;

  newPassword = '';
  confirmPassword = '';

  showNewPassword = false;
  showConfirmPassword = false;

  savingProfile = false;
  changingPassword = false;
  uploadingImage = false;

  toastVisible = false;
  toastMessage = '';
  toastType: ToastType = 'success';

  passwordError = '';

  private toastTimeout: ReturnType<typeof setTimeout> | null = null;

  constructor(
    private authService: AuthService,
    private userService: UserService,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.loadLocalProfileFirst();
    this.refreshProfileFromBackend();
  }

  ngOnDestroy(): void {
    if (this.toastTimeout) {
      clearTimeout(this.toastTimeout);
    }
  }

  private loadLocalProfileFirst(): void {
    const localEmail = localStorage.getItem('email') || 'admin.user@leoni.com';
    const localName = localStorage.getItem('name') || this.extractNameFromEmail(localEmail);
    const localRole = (localStorage.getItem('role') || 'USER').toUpperCase();
    const localImage = this.authService.getProfileImageUrl();

    this.email = localEmail;
    this.name = localName;
    this.role = localRole;
    this.previewImage = localImage;

    this.cdr.detectChanges();
  }

  private refreshProfileFromBackend(): void {
    this.userService.getMyProfile().subscribe({
      next: (user) => {
        this.email = user.email;
        this.name = user.displayName || this.extractNameFromEmail(user.email);
        this.role = (user.role || 'USER').toUpperCase();

        if (user.profileImageUrl) {
          this.previewImage = this.toAbsoluteImageUrl(user.profileImageUrl);
          this.authService.saveProfileImageUrl(this.previewImage);
        }

        localStorage.setItem('email', this.email);
        localStorage.setItem('name', this.name);
        localStorage.setItem('role', this.role);

        this.notifyUiRefresh();
        this.cdr.detectChanges();
      },
      error: () => {
        this.cdr.detectChanges();
      },
    });
  }

  extractNameFromEmail(email: string): string {
    if (!email.includes('@')) {
      return 'user';
    }

    const firstPart = email.split('@')[0];
    return firstPart.split('.')[0];
  }

  toggleNewPassword(): void {
    this.showNewPassword = !this.showNewPassword;
  }

  toggleConfirmPassword(): void {
    this.showConfirmPassword = !this.showConfirmPassword;
  }

  onPasswordInput(): void {
    if (!this.confirmPassword) {
      this.passwordError = '';
      return;
    }

    this.passwordError = this.newPassword !== this.confirmPassword ? 'Passwords do not match.' : '';
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];

    if (!file) {
      return;
    }

    const reader = new FileReader();
    reader.onload = () => {
      this.previewImage = reader.result as string;

      if (this.previewImage) {
        this.authService.saveProfileImageUrl(this.previewImage);
      }

      this.notifyUiRefresh();
      this.showToast('Image preview updated.', 'success');
      this.cdr.detectChanges();
    };
    reader.readAsDataURL(file);

    this.uploadingImage = true;

    this.userService.uploadMyAvatar(file).subscribe({
      next: (updatedUser) => {
        this.uploadingImage = false;

        if (updatedUser.profileImageUrl) {
          this.previewImage = this.toAbsoluteImageUrl(updatedUser.profileImageUrl);
          this.authService.saveProfileImageUrl(this.previewImage);
        }

        this.notifyUiRefresh();
        this.showToast('Profile image updated successfully.', 'success');
        input.value = '';
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.uploadingImage = false;
        this.showToast(
          err?.error?.message || 'Failed to upload image to server. Local preview kept.',
          'error',
        );
        input.value = '';
        this.cdr.detectChanges();
      },
    });
  }

  saveProfile(): void {
    if (this.savingProfile) {
      return;
    }

    const cleanName = this.name.trim() || this.extractNameFromEmail(this.email);

    this.name = cleanName;
    localStorage.setItem('name', this.name);
    this.notifyUiRefresh();

    this.savingProfile = true;
    this.showToast('Saving profile changes...', 'success');
    this.cdr.detectChanges();

    this.userService.updateMyProfile({ displayName: cleanName }).subscribe({
      next: (updatedUser) => {
        this.savingProfile = false;

        this.name = updatedUser.displayName || cleanName;
        this.email = updatedUser.email;
        this.role = (updatedUser.role || 'USER').toUpperCase();

        localStorage.setItem('name', this.name);
        localStorage.setItem('email', this.email);
        localStorage.setItem('role', this.role);

        if (updatedUser.profileImageUrl) {
          this.previewImage = this.toAbsoluteImageUrl(updatedUser.profileImageUrl);
          this.authService.saveProfileImageUrl(this.previewImage);
        }

        this.notifyUiRefresh();
        this.showToast('Name updated successfully.', 'success');
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.savingProfile = false;
        this.showToast(err?.error?.message || 'Failed to update name.', 'error');
        this.cdr.detectChanges();
      },
    });
  }

  changePassword(): void {
    if (this.changingPassword) {
      return;
    }

    this.passwordError = '';

    if (!this.newPassword.trim() || !this.confirmPassword.trim()) {
      this.passwordError = 'Please fill in all password fields.';
      this.showToast('Please fill in all password fields.', 'error');
      this.cdr.detectChanges();
      return;
    }

    if (this.newPassword !== this.confirmPassword) {
      this.passwordError = 'Passwords do not match.';
      this.showToast('Passwords do not match.', 'error');
      this.cdr.detectChanges();
      return;
    }

    this.changingPassword = true;
    this.showToast('Updating password...', 'success');
    this.cdr.detectChanges();

    this.authService.changePassword(this.newPassword).subscribe({
      next: (message) => {
        this.changingPassword = false;
        this.newPassword = '';
        this.confirmPassword = '';
        this.passwordError = '';
        this.showToast(message || 'Password updated successfully.', 'success');
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.changingPassword = false;
        this.showToast(err?.error?.message || err?.error || 'Failed to update password.', 'error');
        this.cdr.detectChanges();
      },
    });
  }

  get displayRole(): string {
    return this.role === 'ADMIN' ? 'Administrator' : 'User';
  }

  get firstLetter(): string {
    return this.name ? this.name.charAt(0).toUpperCase() : 'U';
  }

  private toAbsoluteImageUrl(relativeUrl: string): string {
    return `http://localhost:8200${relativeUrl}?t=${Date.now()}`;
  }

  private notifyUiRefresh(): void {
    window.dispatchEvent(new CustomEvent('user-profile-updated'));
  }

  private showToast(message: string, type: ToastType): void {
    this.toastMessage = message;
    this.toastType = type;
    this.toastVisible = false;
    this.cdr.detectChanges();

    setTimeout(() => {
      this.toastVisible = true;
      this.cdr.detectChanges();

      if (this.toastTimeout) {
        clearTimeout(this.toastTimeout);
      }

      this.toastTimeout = setTimeout(() => {
        this.toastVisible = false;
        this.cdr.detectChanges();
      }, 3200);
    }, 50);
  }
}
