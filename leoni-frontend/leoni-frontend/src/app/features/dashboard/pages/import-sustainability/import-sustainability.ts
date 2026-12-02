import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, NgZone, OnDestroy, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse, HttpEventType } from '@angular/common/http';
import { ImportSustainabilityService } from '../../../../core/services/import-sustainability.service';

type ImportViewState = 'idle' | 'uploading' | 'success' | 'error';

interface SelectedSustainabilityFile {
  file: File;
  name: string;
  type: string;
  status: 'ready' | 'unknown';
}

@Component({
  selector: 'app-import-sustainability',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './import-sustainability.html',
  styleUrls: ['./import-sustainability.css'],
})
export class ImportSustainabilityComponent implements OnInit, OnDestroy {
  files: SelectedSustainabilityFile[] = [];

  year!: number;
  periodType: 'S1' | 'S2' = 'S1';
  periodLabel!: string;

  viewState: ImportViewState = 'idle';
  successMsg = '';
  errorMsg = '';
  progressText = '';
  progressValue = 0;

  isDragOver = false;
  showSuccessAnimation = false;

  fileTypes = ['CRITERIA1', 'CRITERIA2', 'CRITERIA31', 'CRITERIA32', 'CRITERIA4'];

  private resetTimer: ReturnType<typeof setTimeout> | null = null;

  constructor(
    private importSustainabilityService: ImportSustainabilityService,
    private cd: ChangeDetectorRef,
    private zone: NgZone,
  ) {}

  ngOnInit(): void {
    this.initCurrentPeriod();
  }

  ngOnDestroy(): void {
    this.clearResetTimer();
  }

  initCurrentPeriod(): void {
    const now = new Date();
    this.year = now.getFullYear();

    const month = now.getMonth() + 1;
    this.periodType = month <= 6 ? 'S1' : 'S2';

    this.buildPeriodLabel();
  }

  buildPeriodLabel(): void {
    this.periodLabel = `${this.periodType}_${this.year}`;
  }

  onYearChange(): void {
    this.buildPeriodLabel();
  }

  onPeriodChange(): void {
    this.buildPeriodLabel();
  }

  get loading(): boolean {
    return this.viewState === 'uploading';
  }

  get hasUnknownFiles(): boolean {
    return this.files.some((item) => item.status === 'unknown');
  }

  get progressLabel(): string {
    if (this.progressValue >= 100) return 'Completed';
    if (this.progressValue > 0) return 'Importing files...';
    return 'Preparing upload...';
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const selectedFiles = input.files ? Array.from(input.files) : [];

    this.handleSelectedFiles(selectedFiles);

    if (input) input.value = '';
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();

    if (this.loading) return;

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

    if (this.loading) return;

    this.isDragOver = false;

    const droppedFiles = event.dataTransfer?.files ? Array.from(event.dataTransfer.files) : [];
    this.handleSelectedFiles(droppedFiles);
  }

  uploadFiles(): void {
    this.buildPeriodLabel();

    if (this.files.length === 0) {
      this.showError('Please choose sustainability files first.');
      return;
    }

    if (this.hasUnknownFiles) {
      this.showError('Please select the type for unknown files before import.');
      return;
    }

    if (!this.year || !this.periodLabel.trim()) {
      this.showError('Please enter year and period label.');
      return;
    }

    this.clearResetTimer();
    this.resetMessagesOnly();

    this.viewState = 'uploading';
    this.progressValue = 0;
    this.progressText = 'Preparing upload...';
    this.forceUiRefresh();

    this.uploadFileByIndex(0);
  }

  removeFile(index: number): void {
    if (this.loading) return;

    this.files.splice(index, 1);
    this.viewState = 'idle';
    this.resetMessagesOnly();
    this.forceUiRefresh();
  }

  cancelUpload(): void {
    if (this.loading) return;
    this.startNewImport();
  }

  startNewImport(): void {
    this.clearResetTimer();

    this.files = [];
    this.viewState = 'idle';
    this.successMsg = '';
    this.errorMsg = '';
    this.progressText = '';
    this.progressValue = 0;
    this.isDragOver = false;
    this.showSuccessAnimation = false;

    this.initCurrentPeriod();
    this.forceUiRefresh();
  }

  onTypeChange(item: SelectedSustainabilityFile): void {
    item.status = item.type ? 'ready' : 'unknown';
  }

  private uploadFileByIndex(index: number): void {
    const total = this.files.length;

    if (index >= total) {
      this.progressValue = 100;
      this.progressText = 'Import completed';
      this.successMsg = `${total} sustainability file(s) imported successfully for ${this.periodLabel}.`;
      this.files = [];
      this.viewState = 'success';
      this.showSuccessAnimation = true;

      this.forceUiRefresh();
      this.scheduleAutoReset();
      return;
    }

    const currentFile = this.files[index];

    this.progressText = `Importing ${currentFile.name}...`;
    this.progressValue = Math.round((index / total) * 100);
    this.forceUiRefresh();

    this.importSustainabilityService
      .uploadFile(currentFile.file, currentFile.type, this.year, this.periodLabel.trim())
      .subscribe({
        next: (event) => {
          this.zone.run(() => {
            if (event.type === HttpEventType.Sent) {
              this.progressText = `Uploading ${currentFile.name}...`;
              this.forceUiRefresh();
            }

            if (event.type === HttpEventType.UploadProgress) {
              const fileBaseProgress = (index / total) * 100;
              const fileProgressShare = 100 / total;

              if (event.total && event.total > 0) {
                const currentFileProgress = event.loaded / event.total;
                this.progressValue = Math.round(
                  fileBaseProgress + currentFileProgress * fileProgressShare,
                );
              }

              this.progressText = `Uploading ${currentFile.name}...`;
              this.forceUiRefresh();
            }

            if (event.type === HttpEventType.Response) {
              const backendMessage =
                typeof event.body === 'string'
                  ? event.body
                  : event.body?.message || `${currentFile.name} imported successfully.`;

              console.log('IMPORT SUCCESS:', backendMessage);

              this.progressValue = Math.round(((index + 1) / total) * 100);
              this.progressText = backendMessage;
              this.forceUiRefresh();

              setTimeout(() => {
                this.uploadFileByIndex(index + 1);
              }, 250);
            }
          });
        },
        error: (err: HttpErrorResponse) => {
          this.zone.run(() => {
            console.error('IMPORT ERROR FULL:', err);

            this.viewState = 'error';
            this.progressValue = 0;
            this.showSuccessAnimation = false;

            if (typeof err?.error === 'string' && err.error.trim()) {
              this.errorMsg = `${currentFile.name}: ${err.error}`;
            } else if (err?.error?.message) {
              this.errorMsg = `${currentFile.name}: ${err.error.message}`;
            } else if (err.status === 401) {
              this.errorMsg = 'You are not authenticated. Please login again.';
            } else if (err.status === 403) {
              this.errorMsg = 'Access denied. Only ADMIN can import files.';
            } else if (err.status === 0) {
              this.errorMsg =
                'Backend is unreachable. Please verify that Spring Boot is running on port 8200.';
            } else {
              this.errorMsg = `Import failed for ${currentFile.name}.`;
            }

            this.forceUiRefresh();
          });
        },
      });
  }

  private handleSelectedFiles(files: File[]): void {
    this.resetMessagesOnly();

    if (!files.length) return;

    const validFiles: SelectedSustainabilityFile[] = [];

    for (const file of files) {
      const fileName = file.name.toLowerCase();
      const isExcel = fileName.endsWith('.xls') || fileName.endsWith('.xlsx');

      if (!isExcel) {
        this.showError('Please select only Excel files (.xls or .xlsx).');
        return;
      }

      const detectedType = this.detectFileType(file.name);

      validFiles.push({
        file,
        name: file.name,
        type: detectedType,
        status: detectedType ? 'ready' : 'unknown',
      });
    }

    this.files = [...this.files, ...validFiles];

    if (this.files.length > 6) {
      this.files = this.files.slice(0, 6);
      this.showError('You can import maximum 6 files at once.');
      return;
    }

    this.viewState = 'idle';
    this.forceUiRefresh();
  }

  private detectFileType(fileName: string): string {
    const name = fileName.toLowerCase();

    if (name.includes('criteria1') || name.includes('criteria 1')) return 'CRITERIA1';

    if (name.includes('criteria2') || name.includes('criteria 2')) return 'CRITERIA2';

    if (name.includes('criteria 3.1') || name.includes('criteria3.1') || name.includes('3.1')) {
      return 'CRITERIA31';
    }

    if (name.includes('criteria 3.2') || name.includes('criteria3.2') || name.includes('3.2')) {
      return 'CRITERIA32';
    }

    if (name.includes('criteria 4') || name.includes('criteria4')) return 'CRITERIA4';

    return '';
  }

  private showError(message: string): void {
    this.viewState = 'error';
    this.errorMsg = message;
    this.forceUiRefresh();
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

  private resetMessagesOnly(): void {
    this.successMsg = '';
    this.errorMsg = '';
    this.showSuccessAnimation = false;
  }

  private forceUiRefresh(): void {
    setTimeout(() => {
      try {
        this.cd.detectChanges();
      } catch {
        // ignore harmless refresh errors
      }
    });
  }
}
