import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Part {
  id: number;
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
export interface PartsOverview {
  totalParts: number;
  importedParts: number;
  totalSuppliers: number;
  totalRegions: number;
}

export interface PartResponse {
  content: Part[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first?: boolean;
  last?: boolean;
  empty?: boolean;
}

@Injectable({
  providedIn: 'root',
})
export class PartService {
  private apiUrl = 'http://localhost:8200/api/parts';

  constructor(private http: HttpClient) {}

  getParts(
    page: number = 0,
    size: number = 20,
    search: string = '',
    plant: string = '',
    fileType: string = '',
    region: string = '',
    account: string = '',
    supplierName: string = '',
    category: string = '',
  ): Observable<PartResponse> {
    let params = new HttpParams().set('page', page).set('size', size);

    if (search.trim()) params = params.set('search', search.trim());
    if (plant.trim()) params = params.set('plant', plant.trim());
    if (fileType.trim()) params = params.set('fileType', fileType.trim());
    if (region.trim()) params = params.set('region', region.trim());
    if (account.trim()) params = params.set('account', account.trim());
    if (supplierName.trim()) params = params.set('supplierName', supplierName.trim());
    if (category.trim()) params = params.set('category', category.trim());

    return this.http.get<PartResponse>(this.apiUrl, { params });
  }

  getPlants(): Observable<string[]> {
    return this.http.get<string[]>(`${this.apiUrl}/filters/plants`);
  }

  getRegions(): Observable<string[]> {
    return this.http.get<string[]>(`${this.apiUrl}/filters/regions`);
  }

  getAccounts(): Observable<string[]> {
    return this.http.get<string[]>(`${this.apiUrl}/filters/accounts`);
  }

  getSupplierNames(): Observable<string[]> {
    return this.http.get<string[]>(`${this.apiUrl}/filters/supplier-names`);
  }
  getOverview(): Observable<PartsOverview> {
    return this.http.get<PartsOverview>(`${this.apiUrl}/overview`);
  }

  getCategories(): Observable<string[]> {
    return this.http.get<string[]>(`${this.apiUrl}/filters/categories`);
  }
  getSuppliersCount(): Observable<number> {
    return this.http.get<number>(`${this.apiUrl}/suppliers/count`);
  }

  getRegionsCount(): Observable<number> {
    return this.http.get<number>(`${this.apiUrl}/regions/count`);
  }
}
