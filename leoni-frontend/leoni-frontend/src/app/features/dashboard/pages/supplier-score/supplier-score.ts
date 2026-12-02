import { CommonModule, Location } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import {
  SupplierScoreDetails,
  SustainabilityService,
} from '../../../../core/services/sustainability.service';

@Component({
  selector: 'app-supplier-score-details',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './supplier-score.html',
  styleUrls: ['./supplier-score.css'],
})
export class SupplierScoreDetailsComponent implements OnInit {
  loading = false;
  error = '';

  year = 2026;
  periodLabel = 'S1_2026';
  supplierName = '';

  activeTab: 'assessment' | 'compliance' | 'transparency' | 'cooperation' | 'final' = 'assessment';

  details: SupplierScoreDetails | null = null;

  constructor(
    private route: ActivatedRoute,
    private location: Location,
    private sustainabilityService: SustainabilityService,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.route.queryParamMap.subscribe((params) => {
      this.supplierName = params.get('supplierName') || '';
      this.year = Number(params.get('year')) || 2026;
      this.periodLabel = params.get('periodLabel') || 'S1_2026';

      this.loadDetails();
    });
  }

  loadDetails(): void {
    this.loading = true;
    this.error = '';

    this.sustainabilityService
      .getSupplierScoreDetails(this.year, this.periodLabel, this.supplierName)
      .subscribe({
        next: (data) => {
          this.details = data;
          this.loading = false;
          this.cdr.detectChanges();
        },
        error: (err) => {
          console.error(err);
          this.error = 'Failed to load score calculation details.';
          this.loading = false;
          this.cdr.detectChanges();
        },
      });
  }

  setTab(tab: 'assessment' | 'compliance' | 'transparency' | 'cooperation' | 'final'): void {
    this.activeTab = tab;
  }

  goBack(): void {
    this.location.back();
  }

  contribution(score?: number, weight?: number): number {
    return Number((((score || 0) * (weight || 0)) / 100).toFixed(2));
  }
}
