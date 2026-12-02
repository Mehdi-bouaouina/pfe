import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { PartService, Part } from '../../../../core/services/part.service';
import { ChangeDetectorRef, Component, ElementRef, OnInit, ViewChild } from '@angular/core';
@Component({
  selector: 'app-parts',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './parts.html',
  styleUrls: ['./parts.css'],
})
export class PartsComponent implements OnInit {
  parts: Part[] = [];
  loading = false;
  error = '';

  searchTerm = '';
  selectedPlant = '';
  selectedFileType = '';
  selectedRegion = '';
  selectedAccount = '';
  selectedSupplierName = '';
  selectedCategory = '';

  totalElements = 0;
  totalPages = 0;
  currentPage = 0;
  pageSize = 20;
  supplierCount = 0;
  regionCount = 0;
  overviewTotalParts = 0;
  overviewImportedParts = 0;

  plants: string[] = [];
  regions: string[] = [];
  accounts: string[] = [];
  supplierNames: string[] = [];
  categories: string[] = [];
  fileTypeOptions = ['TECHNICAL', 'COMMERCIAL'];

  @ViewChild('tableWrapper') tableWrapperRef!: ElementRef<HTMLDivElement>;

  constructor(
    private partService: PartService,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.loadOverview();
    this.loadFilterOptions();
    this.loadParts();
  }
  loadOverview(): void {
    this.partService.getOverview().subscribe({
      next: (res) => {
        this.overviewTotalParts = res.totalParts ?? 0;
        this.supplierCount = res.totalSuppliers ?? 0;
        this.regionCount = res.totalRegions ?? 0;
        this.overviewImportedParts = res.importedParts ?? 0;
        this.cdr.detectChanges();
      },
      error: (err) => console.error('Parts overview error:', err),
    });
  }

  loadFilterOptions(): void {
    this.partService.getPlants().subscribe({
      next: (res) => (this.plants = res ?? []),
      error: (err) => console.error('Plants filter error:', err),
    });

    this.partService.getRegions().subscribe({
      next: (res) => {
        this.regions = (res ?? []).filter((r) => r && r.trim() !== '');
      },
      error: (err) => console.error('Regions filter error:', err),
    });

    this.partService.getAccounts().subscribe({
      next: (res) => (this.accounts = res ?? []),
      error: (err) => console.error('Accounts filter error:', err),
    });

    this.partService.getSupplierNames().subscribe({
      next: (res) => (this.supplierNames = res ?? []),
      error: (err) => console.error('Supplier names filter error:', err),
    });

    this.partService.getCategories().subscribe({
      next: (res) => (this.categories = res ?? []),
      error: (err) => console.error('Categories filter error:', err),
    });
  }

  loadParts(page: number = 0): void {
    this.loading = true;
    this.error = '';

    this.partService
      .getParts(
        page,
        this.pageSize,
        this.searchTerm,
        this.selectedPlant,
        this.selectedFileType,
        this.selectedRegion,
        this.selectedAccount,
        this.selectedSupplierName,
        this.selectedCategory,
      )
      .subscribe({
        next: (res) => {
          this.parts = res?.content ?? [];
          this.totalElements = Number(res?.totalElements ?? 0);
          this.totalPages = Number(res?.totalPages ?? 0);
          this.currentPage = Number(res?.number ?? 0);
          this.loading = false;
          this.cdr.detectChanges();
        },
        error: (err) => {
          console.error('Parts API error:', err);
          this.loading = false;
          this.error = 'Failed to load parts.';
          this.parts = [];
          this.cdr.detectChanges();
        },
      });
  }

  onSearch(): void {
    this.loadParts(0);
  }

  onLocalFilterChange(): void {
    this.loadParts(0);
  }

  resetFilters(): void {
    this.searchTerm = '';
    this.selectedPlant = '';
    this.selectedFileType = '';
    this.selectedRegion = '';
    this.selectedAccount = '';
    this.selectedSupplierName = '';
    this.selectedCategory = '';
    this.loadParts(0);
  }

  previousPage(): void {
    if (this.currentPage > 0) {
      this.loadParts(this.currentPage - 1);
    }
  }

  nextPage(): void {
    if (this.currentPage < this.totalPages - 1) {
      this.loadParts(this.currentPage + 1);
    }
  }

  onPageSizeChange(event: Event): void {
    const value = Number((event.target as HTMLSelectElement).value);
    this.pageSize = value;
    this.loadParts(0);
  }

  exportCurrentPageToCsv(): void {
    if (!this.parts || this.parts.length === 0) {
      return;
    }

    const headers = [
      'No.',
      'System',
      'Part Number',
      'Leoni P-Number',
      'Name',
      'Plant',
      'Region',
      'Supplier PN',
      'Material Group',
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

    const rows = this.parts.map((part: Part, index: number) => [
      this.getDisplayRowNumber(index),
      part.systemName || '',
      part.partNumber || '',
      part.leoniPNumber || '',
      part.partName || '',
      part.plant || '',
      part.region || '',
      part.supplierPn || '',
      part.materialGroup || '',
      this.formatQuantity(part.quantity),
      part.mdmNumber || '',
      part.category || '',
      part.supplierNumber || '',
      part.supplierName || '',
      part.motherCompany || '',
      part.account || '',
      part.fileType || '',
      part.status || '',
    ]);

    const csvContent =
      headers.join(';') +
      '\r\n' +
      rows.map((row) => row.map((value) => this.escapeCsvValue(value)).join(';')).join('\r\n');

    const BOM = '\uFEFF';

    const blob = new Blob([BOM + csvContent], {
      type: 'text/csv;charset=utf-8;',
    });

    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');

    link.href = url;
    link.download = `parts-page-${this.currentPage + 1}.csv`;

    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);

    window.URL.revokeObjectURL(url);
  }

  private escapeCsvValue(value: unknown): string {
    const text = String(value ?? '').replace(/"/g, '""');
    return `"${text}"`;
  }

  getDisplayRowNumber(index: number): number {
    return this.currentPage * this.pageSize + index + 1;
  }

  get totalParts(): number {
    return this.overviewTotalParts || this.totalElements;
  }
  get importedParts(): number {
    return this.overviewImportedParts;
  }
  get totalSuppliers(): number {
    return Number(this.supplierCount ?? 0);
  }

  get totalRegions(): number {
    return Number(this.regionCount ?? 0);
  }
  formatQuantity(value: number | null | undefined): string {
    if (value === null || value === undefined) {
      return '-';
    }

    return Number(value).toLocaleString();
  }
}
