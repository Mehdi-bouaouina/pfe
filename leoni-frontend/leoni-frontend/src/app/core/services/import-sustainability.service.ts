import { HttpClient, HttpEvent, HttpHeaders } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root',
})
export class ImportSustainabilityService {
  private baseUrl = 'http://localhost:8200/api/sustainability';
  private supplierEmailsUrl = 'http://localhost:8200/api/supplier-emails';

  constructor(private http: HttpClient) {}

  uploadFile(
    file: File,
    type: string,
    year: number,
    periodLabel: string,
  ): Observable<HttpEvent<any>> {
    const formData = new FormData();

    formData.append('file', file);

    if (type !== 'SUPPLIER_CONTACTS') {
      formData.append('year', String(year));
      formData.append('periodLabel', periodLabel);
    }

    let url = `${this.baseUrl}/import`;

    switch (type) {
      case 'CRITERIA1':
        url = `${this.baseUrl}/import/criteria1`;
        break;

      case 'CRITERIA2':
        url = `${this.baseUrl}/import/criteria2`;
        break;

      case 'CRITERIA31':
        url = `${this.baseUrl}/import/criteria31`;
        break;

      case 'CRITERIA32':
        url = `${this.baseUrl}/import/criteria32`;
        break;

      case 'CRITERIA4':
        url = `${this.baseUrl}/import/criteria4`;
        break;

      case 'SUPPLIER_CONTACTS':
        url = `${this.supplierEmailsUrl}/import`;
        break;

      default:
        url = `${this.baseUrl}/import`;
        break;
    }

    const token = localStorage.getItem('token') || '';

    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.post(url, formData, {
      headers,
      observe: 'events',
      reportProgress: true,
      responseType: 'text' as 'json',
    });
  }
}
