import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, NgZone, OnDestroy, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { forkJoin, of, Subject } from 'rxjs';
import { catchError, finalize, takeUntil } from 'rxjs/operators';

import { MetalService, PartMetalComparison } from '../../../../core/services/metal.service';

type ComparisonView = PartMetalComparison & {
  leoniPNumber?: string;
  rawPartNumber?: string;
};

type MetalKey = 'COPPER' | 'SN' | 'GOLD' | 'SILVER' | 'ALUMINIUM' | 'ZINC';

type ComparisonField = 'technical' | 'commercial' | 'delta' | 'percentage';

@Component({
  selector: 'app-metals-comparison',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './metals-comparison.html',
  styleUrls: ['./metals-comparison.css'],
})
export class MetalsComparisonComponent implements OnInit, OnDestroy {
  private destroy$ = new Subject<void>();

  searchTerm = '';
  partNumberTokens: string[] = [];

  selectedMetalKeys: MetalKey[] = [];
  metalsDropdownOpen = false;

  totalTechnical = 0;
  totalCommercial = 0;
  totalDelta = 0;

  currentPage = 0;
  pageSize = 20;
  totalElements = 0;
  totalPages = 0;

  comparisons: ComparisonView[] = [];

  loading = false;
  error = '';

  metals: { key: MetalKey; label: string; short: string }[] = [
    { key: 'COPPER', label: 'Copper', short: 'Cu' },
    { key: 'SN', label: 'Tin', short: 'Sn' },
    { key: 'GOLD', label: 'Gold', short: 'Au' },
    { key: 'SILVER', label: 'Silver', short: 'Ag' },
    { key: 'ALUMINIUM', label: 'Aluminium', short: 'Al' },
    { key: 'ZINC', label: 'Zinc', short: 'Zn' },
  ];

  fields: { key: ComparisonField; label: string }[] = [
    { key: 'technical', label: 'IMDS' },
    { key: 'commercial', label: 'SAP' },
    { key: 'delta', label: 'Δ' },
    { key: 'percentage', label: '%' },
  ];

  constructor(
    private metalService: MetalService,
    private cdr: ChangeDetectorRef,
    private ngZone: NgZone,
  ) {}

  ngOnInit(): void {
    setTimeout(() => {
      this.loadPageData();
    }, 0);
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  get visibleMetals() {
    if (!this.selectedMetalKeys.length) {
      return this.metals;
    }

    return this.metals.filter((metal) => this.selectedMetalKeys.includes(metal.key));
  }

  get visibleMetalsLabel(): string {
    return this.visibleMetals.map((m) => m.short).join(', ');
  }

  loadPageData(): void {
    this.loadTotals();
    this.preparePartNumbers();
    this.loadRowsAndComparison();
  }

  loadTotals(): void {
    forkJoin({
      technical: this.metalService.getTechnicalTotalWeight().pipe(catchError(() => of(0))),

      commercial: this.metalService.getCommercialTotalWeight().pipe(catchError(() => of(0))),
    })
      .pipe(takeUntil(this.destroy$))
      .subscribe(({ technical, commercial }) => {
        this.ngZone.run(() => {
          this.totalTechnical = Number(technical || 0);
          this.totalCommercial = Number(commercial || 0);
          this.totalDelta = this.totalCommercial - this.totalTechnical;

          this.cdr.detectChanges();
        });
      });
  }

  preparePartNumbers(): void {
    const raw = this.searchTerm || '';

    const tokens = raw
      .split(/[\s,;.\n\r\t|/\\]+/)
      .map((x) => x.trim())
      .filter((x) => x.length > 0);

    this.partNumberTokens = Array.from(new Set(tokens));
  }

  loadRowsAndComparison(): void {
    this.loading = true;
    this.error = '';
    this.comparisons = [];

    this.cdr.detectChanges();

    if (this.partNumberTokens.length > 1) {
      this.loadMultiplePartNumbers();
      return;
    }

    const search = this.partNumberTokens[0] || '';

    this.metalService
      .getComparisonPage(this.currentPage, this.pageSize, search)
      .pipe(
        takeUntil(this.destroy$),

        finalize(() => {
          this.cdr.detectChanges();
        }),
      )
      .subscribe({
        next: (res) => {
          this.ngZone.run(() => {
            this.totalElements = res.totalElements ?? 0;
            this.totalPages = res.totalPages ?? 0;
            this.pageSize = res.size ?? this.pageSize;
            this.currentPage = res.number ?? this.currentPage;

            this.comparisons = this.normalizeRows(res.content ?? []);

            this.loading = false;

            this.cdr.detectChanges();
          });
        },

        error: (err) => {
          console.error(err);

          this.error = 'Failed to load comparison data.';
          this.loading = false;

          this.cdr.detectChanges();
        },
      });
  }

  loadMultiplePartNumbers(): void {
    const requests = this.partNumberTokens.map((pn) =>
      this.metalService.getComparisonPage(0, 20, pn).pipe(catchError(() => of(null))),
    );

    forkJoin(requests)
      .pipe(
        takeUntil(this.destroy$),

        finalize(() => {
          this.cdr.detectChanges();
        }),
      )
      .subscribe({
        next: (results) => {
          const rows: any[] = [];

          results.forEach((res: any, index: number) => {
            const searchedPn = this.normalizePn(this.partNumberTokens[index]);

            const exactRow = (res?.content || []).find((row: any) => {
              const pn1 = this.normalizePn(row.leoniPNumber || '');

              const pn2 = this.normalizePn(row.partNumber || '');

              return pn1 === searchedPn || pn2 === searchedPn;
            });

            if (exactRow) {
              rows.push(exactRow);
            }
          });

          const unique = new Map<string, any>();

          rows.forEach((row) => {
            const key = this.normalizePn(row.leoniPNumber || row.partNumber || '');

            if (key && !unique.has(key)) {
              unique.set(key, row);
            }
          });

          this.ngZone.run(() => {
            this.comparisons = this.normalizeRows(Array.from(unique.values()));

            this.totalElements = this.comparisons.length;

            this.totalPages = 1;
            this.currentPage = 0;

            this.loading = false;

            this.cdr.detectChanges();
          });
        },

        error: () => {
          this.error = 'Failed to load selected part numbers.';

          this.loading = false;

          this.cdr.detectChanges();
        },
      });
  }

  normalizePn(value: string): string {
    return String(value || '')
      .trim()
      .toUpperCase();
  }

  normalizeRows(rows: any[]): ComparisonView[] {
    return rows.map((item: any) => ({
      ...item,
      rawPartNumber: item.partNumber,

      partNumber: item.leoniPNumber || item.partNumber || '-',

      leoniPNumber: item.leoniPNumber || item.partNumber || '-',
    }));
  }

  toggleMetalsDropdown(): void {
    this.metalsDropdownOpen = !this.metalsDropdownOpen;
  }

  onMetalCheckboxChange(event: Event, metalKey: MetalKey): void {
    const checked = (event.target as HTMLInputElement).checked;

    if (checked) {
      if (!this.selectedMetalKeys.includes(metalKey)) {
        this.selectedMetalKeys.push(metalKey);
      }
    } else {
      this.selectedMetalKeys = this.selectedMetalKeys.filter((key) => key !== metalKey);
    }
  }

  isMetalChecked(metalKey: MetalKey): boolean {
    return this.selectedMetalKeys.includes(metalKey);
  }

  clearMetalsFilter(): void {
    this.selectedMetalKeys = [];
    this.metalsDropdownOpen = false;
  }
  onEnterSearch(event: Event): void {
    const keyboardEvent = event as KeyboardEvent;

    if (!keyboardEvent.shiftKey) {
      keyboardEvent.preventDefault();
      this.onSearch();
    }
  }
  exportCsv(): void {
    if (!this.comparisons || this.comparisons.length === 0) {
      return;
    }

    // 1️⃣ HEADER
    const headers: string[] = ['Leoni P-Number'];

    this.visibleMetals.forEach((metal: any) => {
      this.fields.forEach((field: any) => {
        headers.push(`${metal.label} ${field.label}`);
      });
    });

    // 2️⃣ ROWS
    const rows = this.comparisons.map((item: any) => {
      const row: any[] = [];

      // Part number
      row.push(this.getDisplayPartNumber(item));

      // Dynamic metals + fields
      this.visibleMetals.forEach((metal: any) => {
        this.fields.forEach((field: any) => {
          const value = this.getCellDisplay(item, metal.key, field.key);
          row.push(value);
        });
      });

      return row;
    });

    // 3️⃣ CSV content (IMPORTANT: ;)
    const csvContent = [
      headers.join(';'),
      ...rows.map((r) => r.map((v) => this.escapeCsvValue(v)).join(';')),
    ].join('\r\n');

    // 4️⃣ BOM (fix Excel encoding)
    const BOM = '\uFEFF';

    const blob = new Blob([BOM + csvContent], {
      type: 'text/csv;charset=utf-8;',
    });

    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');

    link.href = url;
    link.download = 'comparison.csv';

    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);

    window.URL.revokeObjectURL(url);
  }

  private escapeCsvValue(value: unknown): string {
    const text = String(value ?? '').replace(/"/g, '""');
    return `"${text}"`;
  }

  onSearch(): void {
    this.currentPage = 0;

    this.preparePartNumbers();

    this.loadRowsAndComparison();
  }

  resetSearch(): void {
    this.searchTerm = '';
    this.partNumberTokens = [];

    this.selectedMetalKeys = [];

    this.metalsDropdownOpen = false;

    this.currentPage = 0;

    this.loadRowsAndComparison();
  }

  onPageSizeChange(event: Event): void {
    this.pageSize = Number((event.target as HTMLSelectElement).value);

    this.currentPage = 0;

    this.preparePartNumbers();

    this.loadRowsAndComparison();
  }

  previousPage(): void {
    if (this.currentPage > 0 && this.partNumberTokens.length <= 1) {
      this.currentPage--;

      this.loadRowsAndComparison();
    }
  }

  nextPage(): void {
    if (this.currentPage < this.totalPages - 1 && this.partNumberTokens.length <= 1) {
      this.currentPage++;

      this.loadRowsAndComparison();
    }
  }

  getDisplayPartNumber(item: ComparisonView): string {
    return item.leoniPNumber || item.partNumber || '-';
  }

  getMetalValue(item: ComparisonView, metal: MetalKey, field: ComparisonField): number | null {
    let technical: number | null = null;
    let commercial: number | null = null;

    switch (metal) {
      case 'COPPER':
        technical = item.technicalCopper ?? null;

        commercial = item.commercialCopper ?? null;

        break;

      case 'SN':
        technical = item.technicalSn ?? null;
        commercial = item.commercialSn ?? null;

        break;

      case 'GOLD':
        technical = item.technicalGold ?? null;

        commercial = item.commercialGold ?? null;

        break;

      case 'SILVER':
        technical = item.technicalSilver ?? null;

        commercial = item.commercialSilver ?? null;

        break;

      case 'ALUMINIUM':
        technical = item.technicalAluminium ?? null;

        commercial = item.commercialAluminium ?? null;

        break;

      case 'ZINC':
        technical = item.technicalZinc ?? null;

        commercial = item.commercialZinc ?? null;

        break;
    }

    if (this.isMissingValue(technical)) {
      technical = null;
    }

    if (this.isMissingValue(commercial)) {
      commercial = null;
    }

    if (field === 'technical') {
      return technical;
    }

    if (field === 'commercial') {
      return commercial;
    }

    if (technical === null || commercial === null) {
      return null;
    }

    const delta = commercial - technical;

    if (field === 'delta') {
      return delta;
    }

    if (technical === 0) {
      return null;
    }

    return (delta * 100) / technical;
  }

  getCellDisplay(item: ComparisonView, metal: MetalKey, field: ComparisonField): string {
    const value = this.getMetalValue(item, metal, field);

    return field === 'percentage' ? this.formatPercent(value) : this.formatValue(value);
  }

  getCellClass(item: ComparisonView, metal: MetalKey, field: ComparisonField): string {
    const value = this.getMetalValue(item, metal, field);

    const classes = [this.deltaClass(value)];

    if (value === null || value === undefined) {
      classes.push('na-text');
    }

    return classes.join(' ');
  }

  isMissingValue(value: number | null | undefined): boolean {
    return value === null || value === undefined || Number(value) === 0;
  }

  formatValue(value: number | null | undefined): string {
    if (value === null || value === undefined) {
      return '#N/A';
    }

    return `${Number(value).toLocaleString('en-US', {
      minimumFractionDigits: 0,
      maximumFractionDigits: 4,
    })} kg`;
  }

  formatCardValue(value: number | null | undefined): string {
    return `${Number(value || 0).toLocaleString('en-US', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    })} kg`;
  }

  formatPercent(value: number | null | undefined): string {
    if (value === null || value === undefined) {
      return '#N/A';
    }

    return `${Number(value).toLocaleString('en-US', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    })}%`;
  }

  deltaClass(value: number | null | undefined): string {
    if (value === null || value === undefined) {
      return 'na-text';
    }

    if (value > 0) {
      return 'positive';
    }

    if (value < 0) {
      return 'negative';
    }

    return 'neutral';
  }
}
