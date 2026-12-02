import { Injectable } from '@angular/core';
import { HttpClient, HttpEvent, HttpRequest } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface ExcelImportResultDto {
  message: string;
  fileType: string;
  importedParts: number;
  importedMetals: number;
}

@Injectable({
  providedIn: 'root',
})
export class ImportExcelService {
  private apiUrl = 'http://localhost:8200/api/import/metals';

  constructor(private http: HttpClient) {}

  uploadExcel(file: File): Observable<HttpEvent<ExcelImportResultDto>> {
    const formData = new FormData();
    formData.append('file', file);

    const req = new HttpRequest('POST', this.apiUrl, formData, {
      reportProgress: true,
      responseType: 'json',
    });

    return this.http.request<ExcelImportResultDto>(req);
  }
}
