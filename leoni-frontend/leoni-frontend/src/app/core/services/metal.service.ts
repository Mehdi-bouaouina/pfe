import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface MetalsOverview {
  totalMetals: number;
  totalAccounts: number;
  totalSapWeight: number;
  totalImportedMetalRows: number;
  topAccount?: string;
}

export interface MetalSummary {
  metalName: string;
  totalWeight: number;
  occurrences: number;
}

export interface PartMetalComparisonPage {
  content: PartMetalComparison[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

export interface MetalRow {
  id: number;
  metalName: string;
  weight: number;
  accountWeight?: number;
  percentage: number;
  systemName: string;
  partNumber: string;
  leoniPNumber: string;
  partName: string;
  plant: string;
  region: string;
  supplierPn: string;
  materialGroup: string;
  quantity: number;
  mdmNumber: string;
  status: string;
  fileType: string;
  category: string;
  supplierNumber: string;
  supplierName: string;
  motherCompany: string;
  account: string;
}

export interface MetalRowsResponse {
  content: MetalRow[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first?: boolean;
  last?: boolean;
  empty?: boolean;
}

export interface PartMetalComparison {
  partNumber: string;

  technicalCopper: number;
  commercialCopper: number;
  deltaCopper: number;
  percentageCopper: number | null;

  technicalSilver: number;
  commercialSilver: number;
  deltaSilver: number;
  percentageSilver: number | null;

  technicalGold: number;
  commercialGold: number;
  deltaGold: number;
  percentageGold: number | null;

  technicalSn: number;
  commercialSn: number;
  deltaSn: number;
  percentageSn: number | null;

  technicalAluminium: number;
  commercialAluminium: number;
  deltaAluminium: number;
  percentageAluminium: number | null;

  technicalZinc: number;
  commercialZinc: number;
  deltaZinc: number;
  percentageZinc: number | null;
}

@Injectable({
  providedIn: 'root',
})
export class MetalService {
  private http = inject(HttpClient);

  private apiUrl = 'http://localhost:8200/api/metals';
  private comparisonUrl = 'http://localhost:8200/api/comparison';
  private partComparisonUrl = 'http://localhost:8200/api/metals/comparison';

  getOverview(): Observable<MetalsOverview> {
    return this.http.get<MetalsOverview>(`${this.apiUrl}/overview`);
  }

  getSummary(): Observable<MetalSummary[]> {
    return this.http.get<MetalSummary[]>(`${this.apiUrl}/summary`);
  }

  getMetalRows(
    page: number = 0,
    size: number = 20,
    search: string = '',
    metalName: string = '',
    plant: string = '',
    region: string = '',
    supplier: string = '',
    category: string = '',
    account: string = '',
    sourceType: string = '',
    materialGroup: string = '',
  ): Observable<MetalRowsResponse> {
    let params = new HttpParams().set('page', page.toString()).set('size', size.toString());

    if (search.trim()) params = params.set('search', search.trim());
    if (metalName.trim()) params = params.set('metalName', metalName.trim());
    if (plant.trim()) params = params.set('plant', plant.trim());
    if (region.trim()) params = params.set('region', region.trim());
    if (supplier.trim()) params = params.set('supplier', supplier.trim());
    if (category.trim()) params = params.set('category', category.trim());
    if (account.trim()) params = params.set('account', account.trim());
    if (materialGroup.trim()) params = params.set('materialGroup', materialGroup.trim());

    if (sourceType.trim()) {
      params = params.set('sourceType', sourceType.trim());
    }

    return this.http.get<MetalRowsResponse>(`${this.apiUrl}/rows`, { params });
  }

  getComparisonPage(
    page: number = 0,
    size: number = 20,
    search: string = '',
  ): Observable<PartMetalComparisonPage> {
    let params = new HttpParams().set('page', page.toString()).set('size', size.toString());

    if (search.trim()) params = params.set('search', search.trim());

    return this.http.get<PartMetalComparisonPage>(this.partComparisonUrl, { params });
  }

  getGlobalAccountsCount(): Observable<number> {
    return this.http.get<number>(`${this.apiUrl}/accounts/count`);
  }

  getComparisonByPartNumber(partNumber: string): Observable<PartMetalComparison> {
    return this.http.get<PartMetalComparison>(`${this.partComparisonUrl}/${partNumber}`);
  }
  getRegionOptions(): Observable<string[]> {
    return this.http.get<string[]>(`${this.apiUrl}/filters/regions`);
  }

  getMotherCompanyOptions(): Observable<string[]> {
    return this.http.get<string[]>(`${this.apiUrl}/filters/mother-companies`);
  }

  getTechnicalTotalsByMetal(): Observable<Record<string, number>> {
    return this.http.get<Record<string, number>>(`${this.comparisonUrl}/technical`);
  }

  getCommercialTotalsByMetal(): Observable<Record<string, number>> {
    return this.http.get<Record<string, number>>(`${this.comparisonUrl}/commercial`);
  }

  getTechnicalTotalWeight(): Observable<number> {
    return this.http.get<number>(`${this.comparisonUrl}/totals/technical`);
  }

  getCommercialTotalWeight(): Observable<number> {
    return this.http.get<number>(`${this.comparisonUrl}/totals/commercial`);
  }
}
