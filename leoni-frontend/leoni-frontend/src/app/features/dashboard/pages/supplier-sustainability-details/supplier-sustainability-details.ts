import { CommonModule, Location } from '@angular/common';
import { ChangeDetectorRef, Component, OnDestroy, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Subject, takeUntil } from 'rxjs';
import { Router } from '@angular/router';

import {
  AiRiskAnalysis,
  ExplainableAi,
  SupplierSustainability,
  SustainabilityService,
} from '../../../../core/services/sustainability.service';

@Component({
  selector: 'app-supplier-sustainability-details',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './supplier-sustainability-details.html',
  styleUrls: ['./supplier-sustainability-details.css'],
})
export class SupplierSustainabilityDetailsComponent implements OnInit, OnDestroy {
  loading = false;
  aiLoading = false;
  error = '';

  year = new Date().getFullYear();
  periodLabel = this.getCurrentPeriodLabel();

  supplierName = '';
  supplier: SupplierSustainability | null = null;

  riskAnalysis: AiRiskAnalysis | null = null;
  explainability: ExplainableAi | null = null;

  private destroy$ = new Subject<void>();

  constructor(
    private route: ActivatedRoute,
    private location: Location,
    private sustainabilityService: SustainabilityService,
    private cdr: ChangeDetectorRef,
    private router: Router,
  ) {}

  ngOnInit(): void {
    this.supplierName = decodeURIComponent(this.route.snapshot.paramMap.get('supplierName') || '');

    this.route.queryParamMap.pipe(takeUntil(this.destroy$)).subscribe((params) => {
      this.year = Number(params.get('year')) || new Date().getFullYear();

      this.periodLabel = params.get('periodLabel') || this.getCurrentPeriodLabel();

      this.loadSupplier();
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadSupplier(): void {
    this.loading = true;
    this.aiLoading = false;
    this.error = '';

    this.supplier = null;
    this.riskAnalysis = null;
    this.explainability = null;

    this.sustainabilityService
      .getAll(this.year, this.periodLabel)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (suppliers) => {
          const name = this.normalize(this.supplierName);

          this.supplier =
            suppliers.find((s) => this.normalize(s.supplierName) === name) ||
            suppliers.find((s) => this.normalize(s.supplierName).includes(name)) ||
            null;

          if (!this.supplier) {
            this.error = 'Supplier not found.';
          } else if (this.supplier.id) {
            this.loadAiData(this.supplier.id);
          } else {
            this.error = 'Supplier ID not found. Add id in backend response DTO.';
          }

          this.loading = false;
          this.cdr.detectChanges();
        },

        error: (err) => {
          console.error(err);

          this.error = 'Failed to load supplier details.';
          this.loading = false;

          this.cdr.detectChanges();
        },
      });
  }

  loadAiData(supplierId: number): void {
    this.aiLoading = true;

    this.sustainabilityService
      .getRiskAnalysis(supplierId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (data) => {
          this.riskAnalysis = data;
          this.aiLoading = false;

          this.cdr.detectChanges();
        },

        error: (err) => {
          console.error(err);

          this.aiLoading = false;

          this.cdr.detectChanges();
        },
      });

    this.sustainabilityService
      .getExplainability(supplierId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (data) => {
          this.explainability = data;

          this.cdr.detectChanges();
        },

        error: (err) => {
          console.error(err);
        },
      });
  }

  goBack(): void {
    this.location.back();
  }

  getScoreValue(value: unknown): number {
    const score = Number(value || 0);

    return Math.max(0, Math.min(100, score));
  }

  getLevelClass(level?: string): string {
    const normalized = (level || '').toUpperCase();

    if (normalized === 'HIGH') {
      return 'high';
    }

    if (normalized === 'MEDIUM') {
      return 'medium';
    }

    return 'low';
  }

  getLevelLabel(level?: string): string {
    const normalized = (level || '').toUpperCase();

    if (normalized === 'HIGH') {
      return 'A';
    }

    if (normalized === 'MEDIUM') {
      return 'B';
    }

    if (normalized === 'LOW') {
      return 'C';
    }

    return '-';
  }

  getRiskClass(level?: string): string {
    const normalized = (level || '').toUpperCase();

    if (normalized === 'LOW') {
      return 'high';
    }

    if (normalized === 'MEDIUM') {
      return 'medium';
    }

    return 'low';
  }

  getRecommendation(level?: string): string {
    const normalized = (level || '').toUpperCase();

    if (normalized === 'HIGH') {
      return 'Recommended sustainable supplier';
    }

    if (normalized === 'MEDIUM') {
      return 'Needs sustainability improvement';
    }

    return 'Risky supplier for sustainability strategy';
  }

  sendEmailReport(): void {
    console.log('BUTTON CLICKED');

    if (!this.supplier) {
      alert('Supplier not loaded.');
      return;
    }

    this.sustainabilityService
      .getSupplierEmails(this.supplier.supplierName)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (emails) => {
          console.log('Supplier emails:', emails);

          if (!emails || emails.length === 0) {
            alert('No email addresses found for this supplier.');
            return;
          }

          const recipients = emails.join(',');

          const subject =
            `LEONI Sustainability Assessment Report - ` + `${this.supplier?.supplierName}`;

          const body = this.buildEmailBody();

          // Open Outlook Web Compose
          const outlookUrl =
            `https://outlook.office.com/mail/deeplink/compose` +
            `?to=${encodeURIComponent(recipients)}` +
            `&subject=${encodeURIComponent(subject)}` +
            `&body=${encodeURIComponent(body)}`;

          window.open(outlookUrl, '_blank');
        },

        error: (err) => {
          console.error('Email loading error:', err);

          alert('Failed to load supplier emails.');
        },
      });
  }

  private buildEmailBody(): string {
    const supplier = this.supplier;

    if (!supplier) {
      return '';
    }

    const reasons = this.riskAnalysis?.reasons?.length
      ? this.riskAnalysis.reasons.map((r) => `- ${r}`).join('\n')
      : '- No risk reasons available.';

    const improvementPlan = this.riskAnalysis?.improvementPlan?.length
      ? this.riskAnalysis.improvementPlan.map((a) => `- ${a}`).join('\n')
      : '- No improvement plan available.';

    const explanations = this.explainability?.explanation?.length
      ? this.explainability.explanation.map((e) => `- ${e}`).join('\n')
      : '- No AI explanation available.';

    return `
Dear Supplier,

Please find below your LEONI Sustainability Assessment summary.

Supplier: ${supplier.supplierName}
Year: ${this.year}
Period: ${this.periodLabel}

Assessment Score: ${supplier.assessmentScore}
Compliance Score: ${supplier.complianceScore}
Transparency Score: ${supplier.transparencyScore ?? 0}
Cooperation Score: ${supplier.cooperationScore ?? 0}
Final Score: ${supplier.finalScore}

Sustainability Level: ${this.getLevelLabel(supplier.sustainabilityLevel)}
Recommendation: ${this.getRecommendation(supplier.sustainabilityLevel)}

AI Prediction: ${this.getLevelLabel(this.riskAnalysis?.prediction)}
AI Confidence: ${this.riskAnalysis?.confidence ?? '-'}%
Risk Level: ${this.riskAnalysis?.riskLevel ?? '-'}

Risk Reasons:
${reasons}

Improvement Plan:
${improvementPlan}

Explainable AI:
${explanations}

Best regards,
LEONI Purchasing Sustainability Team
`.trim();
  }

  getProbabilityEntries(): {
    label: string;
    displayLabel: string;
    value: number;
  }[] {
    const probabilities = this.riskAnalysis?.probabilities || {};

    return [
      {
        label: 'HIGH',
        displayLabel: 'A',
        value: this.getProbabilityPercent(probabilities['HIGH']),
      },

      {
        label: 'MEDIUM',
        displayLabel: 'B',
        value: this.getProbabilityPercent(probabilities['MEDIUM']),
      },

      {
        label: 'LOW',
        displayLabel: 'C',
        value: this.getProbabilityPercent(probabilities['LOW']),
      },
    ];
  }

  getProbabilityPercent(value: number | undefined): number {
    return Math.round(Number(value || 0) * 100 * 10) / 10;
  }

  getAiInsights(): string[] {
    if (!this.supplier) {
      return [];
    }

    const insights: string[] = [];

    if (this.getScoreValue(this.supplier.assessmentScore) >= 80) {
      insights.push('Strong supplier assessment performance.');
    }

    if (this.getScoreValue(this.supplier.complianceScore) >= 80) {
      insights.push('Good Code of Conduct compliance level.');
    }

    if (this.getScoreValue(this.supplier.transparencyScore) >= 80) {
      insights.push('High transparency with reliable sustainability data.');
    } else if (this.getScoreValue(this.supplier.transparencyScore) < 60) {
      insights.push('Transparency improvement is required.');
    }

    if (this.getScoreValue(this.supplier.cooperationScore) >= 80) {
      insights.push('Supplier shows strong cooperation and engagement.');
    } else if (this.getScoreValue(this.supplier.cooperationScore) < 60) {
      insights.push('Supplier cooperation needs follow-up.');
    }

    if (this.getScoreValue(this.supplier.finalScore) >= 80) {
      insights.push('Supplier is considered a sustainability leader.');
    } else if (this.getScoreValue(this.supplier.finalScore) < 30) {
      insights.push('Supplier requires urgent sustainability review.');
    }

    return insights.length ? insights : ['Supplier requires periodic sustainability monitoring.'];
  }

  private getCurrentPeriodLabel(): string {
    const now = new Date();

    const year = now.getFullYear();

    const semester = now.getMonth() + 1 <= 6 ? 'S1' : 'S2';

    return `${semester}_${year}`;
  }

  private normalize(value?: string): string {
    return (value || '').trim().toLowerCase();
  }

  openScoreDetails(tab: 'assessment' | 'compliance' | 'transparency' | 'cooperation'): void {
    this.router.navigate(['/dashboard/sustainability/score-details'], {
      queryParams: {
        supplierName: this.supplier?.supplierName,
        year: this.year,
        periodLabel: this.periodLabel,
        tab,
      },
    });
  }
}
