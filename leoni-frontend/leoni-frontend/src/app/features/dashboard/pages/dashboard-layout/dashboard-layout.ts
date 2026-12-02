import { CommonModule } from '@angular/common';
import { Component, OnDestroy } from '@angular/core';
import { NavigationEnd, Router, RouterModule } from '@angular/router';
import { filter, Subscription } from 'rxjs';

@Component({
  selector: 'app-dashboard-layout',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './dashboard-layout.html',
  styleUrls: ['./dashboard-layout.css'],
})
export class DashboardLayoutComponent implements OnDestroy {
  userRole = '';
  userName = 'User';
  profileImage = '';
  pageTitle = 'Dashboard';

  private routerSub: Subscription;
  private profileUpdatedHandler = () => this.refreshUserData();

  constructor(private router: Router) {
    this.routerSub = this.router.events
      .pipe(filter((event) => event instanceof NavigationEnd))
      .subscribe(() => {
        this.updatePageTitle();
        this.refreshUserData();
      });

    window.addEventListener('user-profile-updated', this.profileUpdatedHandler);

    this.refreshUserData();
    this.updatePageTitle();
  }

  ngOnDestroy(): void {
    this.routerSub?.unsubscribe();
    window.removeEventListener('user-profile-updated', this.profileUpdatedHandler);
  }

  get isAdmin(): boolean {
    return this.userRole === 'ADMIN';
  }

  get canSeeMetals(): boolean {
    return this.userRole === 'ADMIN' || this.userRole === 'METALS_USER';
  }

  get canSeeParts(): boolean {
    return this.userRole === 'ADMIN' || this.userRole === 'METALS_USER';
  }

  get canSeeMultisourcing(): boolean {
    return this.userRole === 'ADMIN' || this.userRole === 'MULTISOURCING_USER';
  }

  get canSeeSustainability(): boolean {
    return this.userRole === 'ADMIN' || this.userRole === 'SUSTAINABILITY_USER';
  }

  get displayRole(): string {
    if (this.userRole === 'ADMIN') return 'Admin';
    if (this.userRole === 'METALS_USER') return 'Metals User';
    if (this.userRole === 'MULTISOURCING_USER') return 'Multisourcing User';
    if (this.userRole === 'SUSTAINABILITY_USER') return 'Sustainability User';
    return 'User';
  }

  get displayName(): string {
    return this.userName;
  }

  goToProfile(): void {
    this.router.navigate(['/dashboard/profile']);
  }

  logout(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('role');
    localStorage.removeItem('name');
    localStorage.removeItem('email');
    localStorage.removeItem('profileImage');
    localStorage.removeItem('profileImageUrl');
    this.router.navigate(['/auth/login']);
  }

  private refreshUserData(): void {
    this.userRole = (localStorage.getItem('role') || '').toUpperCase();

    this.userName =
      localStorage.getItem('name') || localStorage.getItem('email')?.split('@')[0] || 'User';

    this.profileImage =
      localStorage.getItem('profileImageUrl') || localStorage.getItem('profileImage') || '';
  }

  private updatePageTitle(): void {
    const url = this.router.url;

    if (url.includes('/comparison')) {
      this.pageTitle = 'Comparison Table';
    } else if (url.includes('/dashboard/metals/imds')) {
      this.pageTitle = 'IMDS Data';
    } else if (url.includes('/dashboard/metals/sap')) {
      this.pageTitle = 'SAP Data';
    } else if (url.includes('/dashboard/metals')) {
      this.pageTitle = 'Metals';
    } else if (url.includes('/dashboard/import-sustainability')) {
      this.pageTitle = 'Import Sustainability Files';
    } else if (url.includes('/dashboard/sustainability')) {
      this.pageTitle = 'Sustainability';
    } else if (url.includes('/dashboard/parts')) {
      this.pageTitle = 'Parts';
    } else if (url.includes('/dashboard/profile')) {
      this.pageTitle = 'Profile';
    } else if (url.includes('/dashboard/create-user')) {
      this.pageTitle = 'Create User';
    } else if (url.includes('/dashboard/import-excel')) {
      this.pageTitle = 'Import Excel File';
    } else if (url.includes('/dashboard/multisourcing')) {
      this.pageTitle = 'Multisourcing';
    } else {
      this.pageTitle = 'Dashboard';
    }
  }
}
