import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface MetalAccountWeight {
  accountName: string;
  totalWeight: number;
}

export interface MetalAccountPercentage {
  accountName: string;
  percentage: number;
}

export interface MetalSummary {
  metalName: string;
  totalWeight: number;
  occurrences: number;
}

@Injectable({
  providedIn: 'root',
})
export class MetalChartService {
  private http = inject(HttpClient);
  private apiUrl = 'http://localhost:8200/api/metals';

  getSummary(): Observable<MetalSummary[]> {
    return this.http.get<MetalSummary[]>(`${this.apiUrl}/summary`);
  }

  getWeightByAccount(metalName: string): Observable<MetalAccountWeight[]> {
    return this.http.get<MetalAccountWeight[]>(`${this.apiUrl}/${metalName}/accounts/weight`);
  }

  getPercentageByAccount(metalName: string): Observable<MetalAccountPercentage[]> {
    return this.http.get<MetalAccountPercentage[]>(
      `${this.apiUrl}/${metalName}/accounts/percentage`,
    );
  }

  getTechnicalWeightByAccount(metalName: string): Observable<MetalAccountWeight[]> {
    return this.http.get<MetalAccountWeight[]>(
      `${this.apiUrl}/${metalName}/accounts/weight/technical`,
    );
  }

  getCommercialWeightByAccount(metalName: string): Observable<MetalAccountWeight[]> {
    return this.http.get<MetalAccountWeight[]>(
      `${this.apiUrl}/${metalName}/accounts/weight/commercial`,
    );
  }
}
