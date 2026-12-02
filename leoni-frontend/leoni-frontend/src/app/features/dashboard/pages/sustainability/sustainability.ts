import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnDestroy, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Subject, forkJoin, of } from 'rxjs';
import { catchError, finalize, takeUntil } from 'rxjs/operators';

import { AuthService } from '../../../../core/services/auth.service';

import {
  SupplierSustainability,
  SustainabilityOverview,
  SustainabilityService,
} from '../../../../core/services/sustainability.service';

type PeriodType = 'S1' | 'S2';

@Component({
  selector: 'app-sustainability',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './sustainability.html',
  styleUrls: ['./sustainability.css'],
})
export class SustainabilityComponent implements OnInit, OnDestroy {
  loading = false;
  error = '';

  isAdmin = false;

  year!: number;
  periodType: PeriodType = 'S1';
  periodLabel!: string;

  availableYears: number[] = [];
  availablePeriods: PeriodType[] = ['S1', 'S2'];

  overview: SustainabilityOverview = {
    totalSuppliers: 0,
    averageFinalScore: 0,
    highCount: 0,
    mediumCount: 0,
    lowCount: 0,
  };

  suppliers: SupplierSustainability[] = [];
  filteredSuppliers: SupplierSustainability[] = [];

  searchTerm = '';
  selectedLevel = '';

  currentPage = 0;
  pageSize = 10;

  private destroy$ = new Subject<void>();

  constructor(
    private sustainabilityService: SustainabilityService,
    private authService: AuthService,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.isAdmin = this.authService.getRole() === 'ADMIN';
    this.initCurrentPeriod();
    this.loadData();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  initCurrentPeriod(): void {
    const now = new Date();
    const currentYear = now.getFullYear();
    const currentMonth = now.getMonth() + 1;

    this.year = currentYear;
    this.periodType = currentMonth <= 6 ? 'S1' : 'S2';

    this.availableYears = [];
    for (let y = currentYear - 3; y <= currentYear + 2; y++) {
      this.availableYears.push(y);
    }

    this.buildPeriodLabel();
  }

  buildPeriodLabel(): void {
    this.periodLabel = `${this.periodType}_${this.year}`;
  }

  onYearChange(): void {
    this.buildPeriodLabel();
    this.resetSearchState();
    this.loadData();
  }

  onPeriodChange(): void {
    this.buildPeriodLabel();
    this.resetSearchState();
    this.loadData();
  }

  resetSearchState(): void {
    this.searchTerm = '';
    this.selectedLevel = '';
    this.currentPage = 0;
  }

  loadData(): void {
    this.loading = true;
    this.error = '';

    forkJoin({
      overview: this.sustainabilityService.getOverview(this.year, this.periodLabel).pipe(
        catchError((err) => {
          console.error('Overview error:', err);
          return of({
            totalSuppliers: 0,
            averageFinalScore: 0,
            highCount: 0,
            mediumCount: 0,
            lowCount: 0,
          } as SustainabilityOverview);
        }),
      ),
      suppliers: this.sustainabilityService.getAll(this.year, this.periodLabel).pipe(
        catchError((err) => {
          console.error('Suppliers error:', err);
          return of([] as SupplierSustainability[]);
        }),
      ),
    })
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => {
          this.loading = false;
          this.cdr.detectChanges();
        }),
      )
      .subscribe({
        next: ({ overview, suppliers }) => {
          this.overview = {
            totalSuppliers: Number(overview?.totalSuppliers ?? 0),
            averageFinalScore: Number(overview?.averageFinalScore ?? 0),
            highCount: Number(overview?.highCount ?? 0),
            mediumCount: Number(overview?.mediumCount ?? 0),
            lowCount: Number(overview?.lowCount ?? 0),
          };

          this.suppliers = Array.isArray(suppliers) ? suppliers : [];
          this.applyFilters();
          this.cdr.detectChanges();
        },
        error: (err) => {
          console.error('Sustainability load error:', err);
          this.error = 'Failed to load sustainability data.';
          this.loading = false;
          this.cdr.detectChanges();
        },
      });
  }

  get highPercentage(): number {
    const total = this.suppliers.length || 0;
    return total ? (this.topSuppliersTotal / total) * 100 : 0;
  }

  get mediumPercentage(): number {
    const total = this.suppliers.length || 0;
    return total ? (this.mediumSuppliersTotal / total) * 100 : 0;
  }

  get lowPercentage(): number {
    const total = this.suppliers.length || 0;
    return total ? (this.riskySuppliersTotal / total) * 100 : 0;
  }

  get topSuppliersTotal(): number {
    return this.suppliers.filter((s) => (s.sustainabilityLevel || '').toUpperCase() === 'HIGH')
      .length;
  }

  get mediumSuppliersTotal(): number {
    return this.suppliers.filter((s) => (s.sustainabilityLevel || '').toUpperCase() === 'MEDIUM')
      .length;
  }

  get riskySuppliersTotal(): number {
    return this.suppliers.filter((s) => (s.sustainabilityLevel || '').toUpperCase() === 'LOW')
      .length;
  }

  get searchedSuppliersCount(): number {
    return this.filteredSuppliers.length;
  }

  get topSuppliers(): SupplierSustainability[] {
    return [...this.suppliers]
      .filter((s) => (s.sustainabilityLevel || '').toUpperCase() === 'HIGH')
      .sort((a, b) => Number(b.finalScore || 0) - Number(a.finalScore || 0))
      .slice(0, 5);
  }

  get mediumSuppliers(): SupplierSustainability[] {
    return [...this.suppliers]
      .filter((s) => (s.sustainabilityLevel || '').toUpperCase() === 'MEDIUM')
      .sort((a, b) => Number(b.finalScore || 0) - Number(a.finalScore || 0))
      .slice(0, 5);
  }

  get riskySuppliers(): SupplierSustainability[] {
    return [...this.suppliers]
      .filter((s) => (s.sustainabilityLevel || '').toUpperCase() === 'LOW')
      .sort((a, b) => Number(a.finalScore || 0) - Number(b.finalScore || 0))
      .slice(0, 5);
  }

  get totalElements(): number {
    return this.filteredSuppliers.length;
  }

  get totalPages(): number {
    return Math.max(1, Math.ceil(this.totalElements / this.pageSize));
  }

  get pagedSuppliers(): SupplierSustainability[] {
    const start = this.currentPage * this.pageSize;
    const end = start + this.pageSize;
    return this.filteredSuppliers.slice(start, end);
  }

  get searchTokens(): string[] {
    const rawSearch = this.searchTerm.trim().toLowerCase();

    return rawSearch
      .split(/[\s,;|]+/)
      .map((x) => x.trim())
      .filter((x) => x.length > 0);
  }

  applyFilters(): void {
    const supplierTokens = this.searchTokens;
    const level = this.selectedLevel.trim().toUpperCase();

    this.filteredSuppliers = this.suppliers.filter((supplier) => {
      const supplierName = (supplier.supplierName || '').toLowerCase();

      const matchesSearch =
        supplierTokens.length === 0 || supplierTokens.some((token) => supplierName.includes(token));

      const matchesLevel = !level || (supplier.sustainabilityLevel || '').toUpperCase() === level;

      return matchesSearch && matchesLevel;
    });

    this.currentPage = 0;
    this.cdr.detectChanges();
  }

  onSearchInput(): void {
    this.applyFilters();
  }

  onLevelChange(): void {
    this.applyFilters();
  }

  resetFilters(): void {
    this.searchTerm = '';
    this.selectedLevel = '';
    this.filteredSuppliers = [...this.suppliers];
    this.currentPage = 0;
    this.cdr.detectChanges();
  }

  onPageSizeChange(event: Event): void {
    const value = Number((event.target as HTMLSelectElement).value);
    this.pageSize = value;
    this.currentPage = 0;
    this.cdr.detectChanges();
  }

  previousPage(): void {
    if (this.currentPage > 0) {
      this.currentPage--;
      this.cdr.detectChanges();
    }
  }

  nextPage(): void {
    if (this.currentPage < this.totalPages - 1) {
      this.currentPage++;
      this.cdr.detectChanges();
    }
  }

  getDisplayRowNumber(index: number): number {
    return this.currentPage * this.pageSize + index + 1;
  }

  getLevelClass(level: string): string {
    const normalized = (level || '').toUpperCase();

    if (normalized === 'HIGH') return 'active';
    if (normalized === 'MEDIUM') return 'pending';

    return 'archived';
  }

  getRecommendation(level: string): string {
    const normalized = (level || '').toUpperCase();

    if (normalized === 'HIGH') return 'Recommended sustainable supplier';
    if (normalized === 'MEDIUM') return 'Needs sustainability improvement';

    return 'Risky supplier for sustainability strategy';
  }
  getLevelLabel(level: string): string {
    const normalized = (level || '').toUpperCase();

    if (normalized === 'HIGH') return 'A';
    if (normalized === 'MEDIUM') return 'B';
    if (normalized === 'LOW') return 'C';

    return '-';
  }

  exportCsv(): void {
    if (!this.filteredSuppliers || this.filteredSuppliers.length === 0) {
      return;
    }

    const headers = [
      'No.',
      'Supplier',
      'Assessment Score',
      'Compliance Score',
      'Final Score',
      'Sustainability Level',
      'AI Recommendation',
      'Year',
      'Period',
    ];

    const rows = this.filteredSuppliers.map((supplier, index) => [
      index + 1,
      supplier.supplierName || '-',
      supplier.assessmentScore ?? '',
      supplier.complianceScore ?? '',
      supplier.finalScore ?? '',
      supplier.sustainabilityLevel || '-',
      this.getRecommendation(supplier.sustainabilityLevel),
      this.year,
      this.periodLabel,
    ]);

    const csvContent = [
      headers.join(';'),
      ...rows.map((row) => row.map((value) => this.escapeCsvValue(value)).join(';')),
    ].join('\r\n');

    const BOM = '\uFEFF';

    const blob = new Blob([BOM + csvContent], {
      type: 'text/csv;charset=utf-8;',
    });

    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');

    link.href = url;
    link.download = `sustainability-suppliers-${this.year}-${this.periodLabel}.csv`;

    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);

    window.URL.revokeObjectURL(url);
  }

  private escapeCsvValue(value: unknown): string {
    const text = String(value ?? '').replace(/"/g, '""');
    return `"${text}"`;
  }
}
