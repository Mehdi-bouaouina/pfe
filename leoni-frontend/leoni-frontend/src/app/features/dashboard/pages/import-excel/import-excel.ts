import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, NgZone, OnDestroy } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { HttpErrorResponse, HttpEvent, HttpEventType } from '@angular/common/http';
import {
  ImportExcelService,
  ExcelImportResultDto,
} from '../../../../core/services/import-excel.service';

type ImportViewState = 'idle' | 'uploading' | 'success' | 'error';

@Component({
  selector: 'app-import-excel',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './import-excel.html',
  styleUrls: ['./import-excel.css'],
})
export class ImportExcelComponent implements OnDestroy {
  importType: 'technical' | 'commercial' = 'technical';
  pageTitle = 'Import Technical Excel';

  selectedFile: File | null = null;
  selectedFileName = '';

  viewState: ImportViewState = 'idle';
  successMsg = '';
  errorMsg = '';
  progressText = '';
  progressValue = 0;

  importedParts: number | null = null;
  importedMetals: number | null = null;
  importedFileType = '';

  isDragOver = false;
  showSuccessAnimation = false;

  private processingTimer: ReturnType<typeof setInterval> | null = null;
  private resetTimer: ReturnType<typeof setTimeout> | null = null;

  constructor(
    private route: ActivatedRoute,
    private importExcelService: ImportExcelService,
    private cd: ChangeDetectorRef,
    private zone: NgZone,
  ) {
    this.route.paramMap.subscribe((params) => {
      const type = params.get('type');

      this.importType = type === 'commercial' ? 'commercial' : 'technical';
      this.pageTitle =
        this.importType === 'commercial' ? 'Import Commercial Excel' : 'Import Technical Excel';

      this.startNewImport();
    });
  }

  ngOnDestroy(): void {
    this.stopProcessingAnimation();
    this.clearResetTimer();
  }

  get loading(): boolean {
    return this.viewState === 'uploading';
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files && input.files.length > 0 ? input.files[0] : null;
    this.handleSelectedFile(file, input);
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();

    if (this.loading) {
      return;
    }

    this.isDragOver = true;
    this.forceUiRefresh();
  }

  onDragLeave(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.isDragOver = false;
    this.forceUiRefresh();
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();

    if (this.loading) {
      return;
    }

    this.isDragOver = false;

    const file = event.dataTransfer?.files?.[0] ?? null;
    this.handleSelectedFile(file);
  }

  uploadFile(): void {
    if (!this.selectedFile) {
      this.viewState = 'error';
      this.errorMsg = 'Please choose an Excel file first.';
      this.forceUiRefresh();
      return;
    }

    this.clearResetTimer();
    this.stopProcessingAnimation();
    this.resetMessagesOnly();

    this.viewState = 'uploading';
    this.progressValue = 5;
    this.progressText = 'Preparing upload...';
    this.forceUiRefresh();

    this.importExcelService.uploadExcel(this.selectedFile).subscribe({
      next: (event: HttpEvent<ExcelImportResultDto>) => {
        this.zone.run(() => {
          if (event.type === HttpEventType.Sent) {
            this.progressValue = 15;
            this.progressText = 'Upload started...';
            this.startProcessingAnimation();
            this.forceUiRefresh();
          }

          if (event.type === HttpEventType.UploadProgress) {
            if (event.total && event.total > 0) {
              const uploadProgress = Math.round((event.loaded / event.total) * 100);
              this.progressValue = Math.max(15, Math.min(45, uploadProgress));
            } else {
              this.progressValue = Math.max(this.progressValue, 25);
            }

            this.progressText = 'Uploading file to server...';
            this.forceUiRefresh();
          }

          if (event.type === HttpEventType.Response) {
            const response = event.body;

            this.stopProcessingAnimation();

            this.progressValue = 100;
            this.progressText = 'Import completed';

            this.successMsg = response?.message || 'Excel imported successfully.';
            this.importedParts = response?.importedParts ?? 0;
            this.importedMetals = response?.importedMetals ?? 0;
            this.importedFileType = response?.fileType ?? this.importType.toUpperCase();

            this.showSuccessAnimation = true;
            this.clearSelection();
            this.viewState = 'success';

            this.forceUiRefresh();
            this.scheduleAutoReset();

            console.log('FINAL RESPONSE:', response);
            console.log('VIEW STATE:', this.viewState);
          }
        });
      },
      error: (err: HttpErrorResponse) => {
        this.zone.run(() => {
          console.error('Upload failed:', err);

          this.stopProcessingAnimation();
          this.progressValue = 0;
          this.progressText = '';
          this.showSuccessAnimation = false;
          this.viewState = 'error';

          if (typeof err?.error === 'string' && err.error.trim()) {
            this.errorMsg = err.error;
          } else if (err?.error?.message) {
            this.errorMsg = err.error.message;
          } else if (err.status === 401) {
            this.errorMsg = 'You are not authenticated. Please login again.';
          } else if (err.status === 403) {
            this.errorMsg = 'Access denied. Only ADMIN can import files.';
          } else if (err.status === 500) {
            this.errorMsg = 'Backend processing failed during import.';
          } else if (err.status === 0) {
            this.errorMsg = 'Backend is unreachable. Please verify that Spring Boot is running.';
          } else {
            this.errorMsg = 'Import failed. Please try again.';
          }

          this.forceUiRefresh();
        });
      },
    });
  }

  cancelUpload(): void {
    if (this.loading) {
      return;
    }

    this.startNewImport();
  }

  startNewImport(): void {
    this.stopProcessingAnimation();
    this.clearResetTimer();
    this.clearSelection();

    this.viewState = 'idle';
    this.successMsg = '';
    this.errorMsg = '';
    this.progressText = '';
    this.progressValue = 0;
    this.importedParts = null;
    this.importedMetals = null;
    this.importedFileType = '';
    this.isDragOver = false;
    this.showSuccessAnimation = false;

    this.forceUiRefresh();
  }

  get progressLabel(): string {
    if (this.progressValue >= 100) {
      return 'Completed';
    }

    if (this.progressValue >= 45) {
      return 'Processing on server...';
    }

    if (this.progressValue > 0) {
      return 'Uploading file...';
    }

    return 'Preparing upload...';
  }

  private startProcessingAnimation(): void {
    this.stopProcessingAnimation();

    this.processingTimer = setInterval(() => {
      this.zone.run(() => {
        if (!this.loading) {
          this.stopProcessingAnimation();
          return;
        }

        if (this.progressValue < 45) {
          this.progressValue = 45;
          this.progressText = 'File uploaded. Processing data on server...';
          this.forceUiRefresh();
          return;
        }

        if (this.progressValue < 90) {
          this.progressValue += 3;
          this.progressText = 'Processing imported rows on server...';
          this.forceUiRefresh();
        }
      });
    }, 400);
  }

  private stopProcessingAnimation(): void {
    if (this.processingTimer) {
      clearInterval(this.processingTimer);
      this.processingTimer = null;
    }
  }

  private scheduleAutoReset(): void {
    this.clearResetTimer();

    this.resetTimer = setTimeout(() => {
      this.zone.run(() => {
        this.startNewImport();
      });
    }, 10000);
  }

  private clearResetTimer(): void {
    if (this.resetTimer) {
      clearTimeout(this.resetTimer);
      this.resetTimer = null;
    }
  }

  private handleSelectedFile(file: File | null, input?: HTMLInputElement): void {
    this.resetMessagesOnly();

    if (!file) {
      this.clearSelection();
      this.forceUiRefresh();
      return;
    }

    const fileName = file.name.toLowerCase();
    const isExcel = fileName.endsWith('.xls') || fileName.endsWith('.xlsx');

    if (!isExcel) {
      this.viewState = 'error';
      this.errorMsg = 'Please select a valid Excel file (.xls or .xlsx).';
      this.clearSelection();

      if (input) {
        input.value = '';
      }

      this.forceUiRefresh();
      return;
    }

    this.viewState = 'idle';
    this.selectedFile = file;
    this.selectedFileName = file.name;
    this.forceUiRefresh();
  }

  private clearSelection(): void {
    this.selectedFile = null;
    this.selectedFileName = '';
  }

  private resetMessagesOnly(): void {
    this.successMsg = '';
    this.errorMsg = '';
    this.importedParts = null;
    this.importedMetals = null;
    this.importedFileType = '';
    this.showSuccessAnimation = false;
  }

  private forceUiRefresh(): void {
    setTimeout(() => {
      try {
        this.cd.detectChanges();
      } catch {
        // ignore harmless dev-time refresh errors
      }
    });
  }
}
