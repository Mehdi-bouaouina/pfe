import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface SupplierSustainability {
  id?: number;
  supplierName: string;
  assessmentScore: number;
  complianceScore: number;
  transparencyScore?: number;
  cooperationScore?: number;
  finalScore: number;
  sustainabilityLevel: string;
  sourceFileName?: string;
  importType?: string;
  aiPrediction?: string;
  aiConfidence?: number;
  aiRecommendation?: string;
}

export interface SustainabilityOverview {
  totalSuppliers: number;
  averageFinalScore: number;
  highCount: number;
  mediumCount: number;
  lowCount: number;
}

export interface AiRiskAnalysis {
  supplierId: number;
  supplierName: string;
  prediction: string;
  confidence: number;
  probabilities: Record<string, number>;
  recommendation: string;
  riskLevel: string;
  reasons: string[];
  improvementPlan: string[];
}

export interface ExplainableAi {
  supplierId: number;
  supplierName: string;
  prediction: string;
  confidence: number;
  topFactors: string[];
  explanation: string[];
}
export interface SupplierScoreDetails {
  supplierName: string;

  assessmentScore: number;
  complianceScore: number;
  transparencyScore: number;
  cooperationScore: number;
  finalScore: number;

  sustainabilityLevel: string;

  transparencyDetails: any[];
  complianceDetails: any;

  cooperationComment?: string;
  cooperationRating?: number;

  finalFormula: string;
}

@Injectable({
  providedIn: 'root',
})
export class SustainabilityService {
  private http = inject(HttpClient);

  private apiUrl = 'http://localhost:8200/api/sustainability';
  private aiUrl = 'http://localhost:8200/api/ai';
  private supplierEmailsUrl = 'http://localhost:8200/api/supplier-emails';

  private buildPeriodParams(year: number, periodLabel: string): HttpParams {
    return new HttpParams().set('year', String(year)).set('periodLabel', periodLabel);
  }

  getAll(year: number, periodLabel: string): Observable<SupplierSustainability[]> {
    return this.http.get<SupplierSustainability[]>(`${this.apiUrl}/all`, {
      params: this.buildPeriodParams(year, periodLabel),
    });
  }

  getOverview(year: number, periodLabel: string): Observable<SustainabilityOverview> {
    return this.http.get<SustainabilityOverview>(`${this.apiUrl}/overview`, {
      params: this.buildPeriodParams(year, periodLabel),
    });
  }

  getRiskAnalysis(supplierId: number): Observable<AiRiskAnalysis> {
    return this.http.get<AiRiskAnalysis>(`${this.aiUrl}/risk-analysis/supplier/${supplierId}`);
  }

  getExplainability(supplierId: number): Observable<ExplainableAi> {
    return this.http.get<ExplainableAi>(`${this.aiUrl}/explain/supplier/${supplierId}`);
  }

  getSupplierEmails(supplierName: string): Observable<string[]> {
    return this.http.get<string[]>(`${this.supplierEmailsUrl}/${encodeURIComponent(supplierName)}`);
  }
  getSupplierScoreDetails(
    year: number,
    periodLabel: string,
    supplierName: string,
  ): Observable<SupplierScoreDetails> {
    return this.http.get<SupplierScoreDetails>(`${this.apiUrl}/supplier-score-details`, {
      params: new HttpParams()
        .set('year', String(year))
        .set('periodLabel', periodLabel)
        .set('supplierName', supplierName),
    });
  }
}
