import { CommonModule } from '@angular/common';
import {
  AfterViewInit,
  ChangeDetectorRef,
  Component,
  OnDestroy,
  OnInit,
  inject,
} from '@angular/core';
import { ActivatedRoute, RouterModule } from '@angular/router';
import Chart from 'chart.js/auto';
import { forkJoin } from 'rxjs';

import {
  MetalAccountPercentage,
  MetalAccountWeight,
  MetalChartService,
  MetalSummary,
} from '../../../../core/services/metal-chart.service';

@Component({
  selector: 'app-metal-details',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './metal-details.html',
  styleUrls: ['./metal-details.css'],
})
export class MetalDetailsComponent implements OnInit, AfterViewInit, OnDestroy {
  private route = inject(ActivatedRoute);
  private chartService = inject(MetalChartService);
  private cdr = inject(ChangeDetectorRef);

  metalName = '';
  displayName = '';
  metalImage = '';

  loading = false;
  error = '';

  totalMetals = '0.00 kg';
  totalAccounts = 0;
  topAccount = '-';

  private weightChart?: Chart;
  private percentageChart?: Chart;
  private technicalChart?: Chart;
  private commercialChart?: Chart;

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => {
      this.metalName = this.normalizeMetal(params.get('metalName') || params.get('name') || '');
      this.displayName = this.getDisplayName(this.metalName);
      this.metalImage = this.getMetalImage(this.metalName);

      this.destroyCharts();
      this.loadData();
    });
  }

  ngAfterViewInit(): void {}

  ngOnDestroy(): void {
    this.destroyCharts();
  }

  loadData(): void {
    this.loading = true;
    this.error = '';

    forkJoin({
      summary: this.chartService.getSummary(),
      commercialData: this.chartService.getCommercialWeightByAccount(this.metalName),
      technicalData: this.chartService.getTechnicalWeightByAccount(this.metalName),
      percentageData: this.chartService.getPercentageByAccount(this.metalName),
    }).subscribe({
      next: ({ summary, commercialData, technicalData, percentageData }) => {
        const accounts = this.buildAccounts(commercialData, technicalData);

        const commercialAligned = this.alignData(accounts, commercialData);
        const technicalAligned = this.alignData(accounts, technicalData);
        const percentageAligned = this.alignPercentage(accounts, percentageData);

        const selectedMetal = summary.find(
          (item: MetalSummary) => this.normalizeMetal(item.metalName) === this.metalName,
        );

        this.totalAccounts = commercialAligned.filter(
          (item) => Number(item.totalWeight || 0) > 0,
        ).length;

        this.totalMetals = this.formatWeight(Number(selectedMetal?.totalWeight || 0));
        this.topAccount = this.getTopAccount(commercialAligned);

        setTimeout(() => {
          this.renderWeightChart(commercialAligned);
          this.renderPercentageChart(percentageAligned);
          this.renderTechnicalChart(technicalAligned);
          this.renderCommercialChart(commercialAligned);
        }, 0);

        this.loading = false;
        this.cdr.detectChanges();
      },
      error: () => this.handleError(),
    });
  }

  buildAccounts(
    commercialData: MetalAccountWeight[],
    technicalData: MetalAccountWeight[],
  ): string[] {
    const accounts = new Set<string>();

    commercialData.forEach((item) => accounts.add(this.cleanAccount(item.accountName)));
    technicalData.forEach((item) => accounts.add(this.cleanAccount(item.accountName)));

    return Array.from(accounts)
      .filter((a) => a !== 'UNKNOWN')
      .sort();
  }

  alignData(accounts: string[], data: MetalAccountWeight[]): MetalAccountWeight[] {
    return accounts.map((account) => {
      const found = data.find((item) => this.cleanAccount(item.accountName) === account);

      return {
        accountName: account,
        totalWeight: Number(found?.totalWeight || 0),
      };
    });
  }

  alignPercentage(accounts: string[], data: MetalAccountPercentage[]): MetalAccountPercentage[] {
    return accounts.map((account) => {
      const found = data.find((item) => this.cleanAccount(item.accountName) === account);

      return {
        accountName: account,
        percentage: Number(found?.percentage || 0),
      };
    });
  }

  renderWeightChart(data: MetalAccountWeight[]): void {
    const canvas = document.getElementById('weightChart') as HTMLCanvasElement | null;
    if (!canvas) return;

    this.weightChart?.destroy();

    this.weightChart = new Chart(canvas, {
      type: 'bar',
      data: {
        labels: data.map((item) => item.accountName),
        datasets: [
          {
            label: `${this.displayName} Weight (kg)`,
            data: data.map((item) => item.totalWeight),
            borderRadius: 12,
          },
        ],
      },
      options: this.chartOptionsKg(),
    });
  }

  renderPercentageChart(data: MetalAccountPercentage[]): void {
    const canvas = document.getElementById('percentageChart') as HTMLCanvasElement | null;
    if (!canvas) return;

    this.percentageChart?.destroy();

    this.percentageChart = new Chart(canvas, {
      type: 'doughnut',
      data: {
        labels: data.map((item) => item.accountName),
        datasets: [
          {
            data: data.map((item) => item.percentage),
          },
        ],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        cutout: '62%',
        plugins: {
          tooltip: {
            callbacks: {
              label: (context) => `${context.label}: ${Number(context.raw || 0).toFixed(2)} %`,
            },
          },
        },
      },
    });
  }

  renderTechnicalChart(data: MetalAccountWeight[]): void {
    const canvas = document.getElementById('technicalChart') as HTMLCanvasElement | null;
    if (!canvas) return;

    this.technicalChart?.destroy();

    this.technicalChart = new Chart(canvas, {
      type: 'bar',
      data: {
        labels: data.map((item) => item.accountName),
        datasets: [
          {
            label: 'Technical IMDS (kg)',
            data: data.map((item) => item.totalWeight),
            borderRadius: 12,
          },
        ],
      },
      options: this.chartOptionsKg(),
    });
  }

  renderCommercialChart(data: MetalAccountWeight[]): void {
    const canvas = document.getElementById('commercialChart') as HTMLCanvasElement | null;
    if (!canvas) return;

    this.commercialChart?.destroy();

    this.commercialChart = new Chart(canvas, {
      type: 'bar',
      data: {
        labels: data.map((item) => item.accountName),
        datasets: [
          {
            label: 'Commercial SAP (kg)',
            data: data.map((item) => item.totalWeight),
            borderRadius: 12,
          },
        ],
      },
      options: this.chartOptionsKg(),
    });
  }

  chartOptionsKg(): any {
    return {
      responsive: true,
      maintainAspectRatio: false,
      plugins: {
        tooltip: {
          callbacks: {
            label: (context: any) =>
              `${context.dataset.label}: ${this.formatWeight(Number(context.raw || 0))}`,
          },
        },
      },
      scales: {
        y: {
          ticks: {
            callback: (value: any) => `${Number(value).toLocaleString('en-US')} kg`,
          },
        },
      },
    };
  }

  getTopAccount(data: MetalAccountWeight[]): string {
    const validData = data.filter((item) => Number(item.totalWeight || 0) > 0);

    if (!validData.length) return '-';

    const top = [...validData].sort(
      (a, b) => Number(b.totalWeight || 0) - Number(a.totalWeight || 0),
    )[0];

    return top?.accountName || '-';
  }

  formatWeight(value: number): string {
    return `${Number(value || 0).toLocaleString('en-US', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    })} kg`;
  }

  cleanAccount(value: string | null | undefined): string {
    return String(value || 'UNKNOWN')
      .trim()
      .toUpperCase();
  }

  normalizeMetal(value: string): string {
    const metal = String(value || '')
      .toUpperCase()
      .trim();

    if (metal === 'TIN') return 'SN';
    if (metal === 'AL' || metal === 'ALUMINUM') return 'ALUMINIUM';

    return metal;
  }

  getDisplayName(value: string): string {
    const names: Record<string, string> = {
      COPPER: 'Copper',
      SN: 'Tin',
      GOLD: 'Gold',
      SILVER: 'Silver',
      ALUMINIUM: 'Aluminium',
      ZINC: 'Zinc',
    };

    return names[this.normalizeMetal(value)] || value;
  }

  getMetalImage(value: string): string {
    const images: Record<string, string> = {
      COPPER: 'assets/metals/copper.png',
      SN: 'assets/metals/SN.jpg',
      GOLD: 'assets/metals/gold.png',
      SILVER: 'assets/metals/silver.png',
      ALUMINIUM: 'assets/metals/aluminium.png',
      ZINC: 'assets/metals/zinc.png',
    };

    return images[this.normalizeMetal(value)] || 'assets/metals/copper.png';
  }

  handleError(): void {
    this.error = 'Failed to load metal analytics.';
    this.loading = false;
    this.cdr.detectChanges();
  }

  destroyCharts(): void {
    this.weightChart?.destroy();
    this.percentageChart?.destroy();
    this.technicalChart?.destroy();
    this.commercialChart?.destroy();

    this.weightChart = undefined;
    this.percentageChart = undefined;
    this.technicalChart = undefined;
    this.commercialChart = undefined;
  }
}
