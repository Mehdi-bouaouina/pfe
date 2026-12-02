import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, NgZone, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';

import {
  MetalRow,
  MetalService,
  MetalSummary,
  MetalsOverview,
} from '../../../../core/services/metal.service';

interface MetalCardView {
  metalName: string;
  sapCount: string;
  status: 'Active' | 'Limited' | 'Low';
  image: string;
}

@Component({
  selector: 'app-metals',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './metals.html',
  styleUrls: ['./metals.css'],
})
export class MetalsComponent implements OnInit {
  private metalService = inject(MetalService);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);
  private ngZone = inject(NgZone);

  overview: MetalsOverview = {
    totalMetals: 0,
    totalAccounts: 0,
    totalSapWeight: 0,
    totalImportedMetalRows: 0,
    topAccount: '-',
  };

  metals: MetalCardView[] = [];
  metalRows: MetalRow[] = [];

  error = '';
  cardsLoading = false;
  rowsLoading = false;

  topMetalByWeight = '';

  currentPage = 0;
  pageSize = 10;
  totalElements = 0;
  totalPages = 0;

  selectedMetal = '';
  selectedRegion = '';
  selectedMotherCompany = '';
  selectedFileType = '';
  partNumberListText = '';

  metalFilterOptions: string[] = ['COPPER', 'SN', 'GOLD', 'SILVER', 'ALUMINIUM', 'ZINC'];
  regionFilterOptions: string[] = [];
  motherCompanyFilterOptions: string[] = [];

  ngOnInit(): void {
    this.loadMetalCardsAndStats();
    this.loadAccountsCountFast();
    this.loadGlobalFilterOptions();
    this.loadMetalRows();
  }

  loadGlobalFilterOptions(): void {
    this.metalService.getRegionOptions().subscribe({
      next: (regions) => {
        this.regionFilterOptions = this.uniqueSorted(regions);
        this.cdr.detectChanges();
      },
      error: (err) => console.error('REGION OPTIONS ERROR:', err),
    });

    this.metalService.getMotherCompanyOptions().subscribe({
      next: (companies) => {
        this.motherCompanyFilterOptions = this.uniqueSorted(companies);
        this.cdr.detectChanges();
      },
      error: (err) => console.error('MOTHER COMPANY OPTIONS ERROR:', err),
    });
  }

  loadMetalCardsAndStats(): void {
    this.cardsLoading = true;
    this.cdr.detectChanges();

    this.metalService.getSummary().subscribe({
      next: (summary) => {
        this.ngZone.run(() => {
          const orderedMetals = ['COPPER', 'SN', 'GOLD', 'SILVER', 'ALUMINIUM', 'ZINC'];

          this.metals = orderedMetals.map((metalName) => {
            const found = summary.find((item) => this.normalizeMetal(item.metalName) === metalName);
            const weight = found?.totalWeight || 0;

            return {
              metalName,
              sapCount: this.formatWeightKg(weight),
              status: this.getMetalStatus(weight),
              image: this.getMetalImage(metalName),
            };
          });

          const totalWeight = summary.reduce((sum, item) => sum + Number(item.totalWeight || 0), 0);

          this.overview = {
            ...this.overview,
            totalMetals: summary.length || this.metals.length,
            totalSapWeight: totalWeight,
          };

          this.topMetalByWeight = this.getTopMetal(summary);
          this.cardsLoading = false;
          this.cdr.detectChanges();
        });
      },
      error: (err) => {
        console.error('SUMMARY ERROR:', err);
        this.error = 'Failed to load metals cards.';
        this.cardsLoading = false;
        this.cdr.detectChanges();
      },
    });
  }

  loadAccountsCountFast(): void {
    this.metalService.getGlobalAccountsCount().subscribe({
      next: (count) => {
        this.ngZone.run(() => {
          this.overview = {
            ...this.overview,
            totalAccounts: count ?? 0,
          };
          this.cdr.detectChanges();
        });
      },
      error: (err) => console.error('FAST ACCOUNTS ERROR:', err),
    });
  }

  loadMetalRows(): void {
    this.rowsLoading = true;
    this.error = '';
    this.cdr.detectChanges();

    const partNumbers = this.getPartNumberList();
    const singlePartSearch = partNumbers.length === 1 ? partNumbers[0] : '';

    this.metalService
      .getMetalRows(
        this.currentPage,
        this.pageSize,
        singlePartSearch,
        this.selectedMetal,
        '',
        this.selectedRegion,
        '',
        '',
        '',
        this.selectedFileType || '',
        '',
      )
      .subscribe({
        next: (res) => {
          this.ngZone.run(() => {
            let rows = res.content || [];

            if (partNumbers.length > 1) {
              const cleanedList = partNumbers.map((pn) => this.clean(pn));

              rows = rows.filter((row) => {
                const pn1 = this.clean(row.partNumber);
                const pn2 = this.clean(row.leoniPNumber);
                return cleanedList.includes(pn1) || cleanedList.includes(pn2);
              });
            }

            if (this.selectedMotherCompany) {
              rows = rows.filter(
                (row) => this.clean(row.motherCompany) === this.clean(this.selectedMotherCompany),
              );
            }

            this.metalRows = rows;
            this.totalElements = res.totalElements || rows.length;
            this.totalPages = res.totalPages || 1;
            this.currentPage = res.number || 0;
            this.pageSize = res.size || this.pageSize;

            this.rowsLoading = false;
            this.cdr.detectChanges();
          });
        },
        error: (err) => {
          console.error('ROWS ERROR:', err);
          this.error = 'Failed to load metal rows.';
          this.rowsLoading = false;
          this.cdr.detectChanges();
        },
      });
  }

  applyTableFilters(): void {
    this.currentPage = 0;
    this.loadMetalRows();
  }

  resetTableFilters(): void {
    this.selectedMetal = '';
    this.selectedRegion = '';
    this.selectedMotherCompany = '';
    this.selectedFileType = '';
    this.partNumberListText = '';
    this.currentPage = 0;
    this.loadMetalRows();
  }

  onPageSizeChange(event: Event): void {
    this.pageSize = Number((event.target as HTMLSelectElement).value);
    this.currentPage = 0;
    this.loadMetalRows();
  }

  uniqueSorted(values: unknown[]): string[] {
    return Array.from(
      new Set(
        values
          .filter((v) => v !== null && v !== undefined)
          .map((v) => String(v).trim())
          .filter((v) => v !== '' && v !== '-'),
      ),
    ).sort((a, b) => a.localeCompare(b));
  }

  getPartNumberList(): string[] {
    return this.partNumberListText
      .split(/[\n,; ]+/)
      .map((value) => value.trim())
      .filter((value) => value.length > 0);
  }

  openMetalDetails(metalName: string): void {
    this.router.navigate(['/dashboard/metals', metalName]);
  }

  trackByMetal(index: number, metal: MetalCardView): string {
    return metal.metalName;
  }

  getDisplayRowNumber(index: number): number {
    return this.currentPage * this.pageSize + index + 1;
  }

  formatWeight(value: number | null | undefined): string {
    if (value === null || value === undefined) return '#N/A';

    return `${Number(value).toLocaleString('en-US', {
      minimumFractionDigits: 0,
      maximumFractionDigits: 6,
    })} kg`;
  }

  formatWeightKg(value: number | null | undefined): string {
    return `${Number(value || 0).toLocaleString('en-US', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    })} kg`;
  }

  formatPercentage(value: number | null | undefined): string {
    if (value === null || value === undefined || Number(value) === 0) return '#N/A';

    return `${Number(value).toLocaleString('en-US', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    })} %`;
  }

  getMetalStatus(weight: number): 'Active' | 'Limited' | 'Low' {
    if (weight >= 1000) return 'Active';
    if (weight >= 100) return 'Limited';
    return 'Low';
  }

  getTopMetal(summary: MetalSummary[]): string {
    if (!summary || summary.length === 0) return '-';

    const top = [...summary].sort((a, b) => (b.totalWeight || 0) - (a.totalWeight || 0))[0];
    return top?.metalName || '-';
  }

  normalizeMetal(metalName: string): string {
    const value = (metalName || '').toUpperCase().trim();

    if (value === 'TIN') return 'SN';
    if (value === 'AL' || value === 'ALUMINUM') return 'ALUMINIUM';

    return value;
  }

  getMetalImage(metalName: string): string {
    const metal = this.normalizeMetal(metalName);

    const images: Record<string, string> = {
      COPPER: 'assets/metals/copper.png',
      SN: 'assets/metals/SN.jpg',
      GOLD: 'assets/metals/gold.png',
      SILVER: 'assets/metals/silver.png',
      ALUMINIUM: 'assets/metals/aluminium.png',
      ZINC: 'assets/metals/zinc.png',
    };

    return images[metal] || this.fallbackImage();
  }

  onImageError(event: Event): void {
    const img = event.target as HTMLImageElement;
    img.src = this.fallbackImage();
  }

  exportCsv(): void {
    if (!this.metalRows || this.metalRows.length === 0) return;

    const headers = [
      'No.',
      'Metal',
      'Weight',
      'Percentage',
      'System',
      'Part Number',
      'Leoni P-Number',
      'Name',
      'Plant',
      'Region',
      'Quantity',
      'MDM-Number',
      'Category',
      'Supplier Number',
      'Supplier Name',
      'Mother Company',
      'Account',
      'File Type',
      'Status',
    ];

    const rows = this.metalRows.map((row: any, index: number) => [
      this.getDisplayRowNumber(index),
      row.metalName || '',
      row.fileType === 'COMMERCIAL'
        ? `${Number((row.accountWeight || row.weight || 0) * 100).toLocaleString('en-US', {
            minimumFractionDigits: 0,
            maximumFractionDigits: 2,
          })}%`
        : this.formatWeight(row.accountWeight || row.weight),
      this.formatPercentage(row.percentage),
      row.systemName || '',
      row.partNumber || '',
      row.leoniPNumber || '',
      row.partName || '',
      row.plant || '',
      row.region || '',
      row.quantity || '',
      row.mdmNumber || '',
      row.category || '',
      row.supplierNumber || '',
      row.supplierName || '',
      row.motherCompany || '',
      row.account || '',
      row.fileType || '',
      row.status || '',
    ]);

    const csvContent = [
      headers.join(';'),
      ...rows.map((row) => row.map((value) => this.escapeCsvValue(value)).join(';')),
    ].join('\r\n');

    const bom = '\uFEFF';

    const blob = new Blob([bom + csvContent], {
      type: 'text/csv;charset=utf-8;',
    });

    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');

    link.href = url;
    link.download = `metals-page-${this.currentPage + 1}.csv`;

    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);

    window.URL.revokeObjectURL(url);
  }

  private escapeCsvValue(value: unknown): string {
    const text = String(value ?? '').replace(/"/g, '""');
    return `"${text}"`;
  }

  fallbackImage(): string {
    return (
      'data:image/svg+xml;utf8,' +
      encodeURIComponent(`
        <svg xmlns="http://www.w3.org/2000/svg" width="80" height="80">
          <rect width="100%" height="100%" rx="14" fill="#eef5fc"/>
          <text x="50%" y="54%" text-anchor="middle" font-size="13" fill="#143b67" font-family="Arial" font-weight="700">Metal</text>
        </svg>
      `)
    );
  }

  previousPage(): void {
    if (this.currentPage > 0) {
      this.currentPage--;
      this.loadMetalRows();
    }
  }

  nextPage(): void {
    if (this.currentPage < this.totalPages - 1) {
      this.currentPage++;
      this.loadMetalRows();
    }
  }

  clean(value: string | null | undefined): string {
    return String(value || '')
      .trim()
      .toLowerCase();
  }
}
