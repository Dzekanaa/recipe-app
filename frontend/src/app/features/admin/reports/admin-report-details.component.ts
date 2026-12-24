import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { apiErrorMessage, fileUrl } from '../../../core/api';
import {
  Complaint,
  COMPLAINT_STATUS_LABELS,
  complaintReasonLabel,
} from '../../../core/models/complaint.model';
import { RecipeDetails } from '../../../core/models/recipe.model';
import { RecipeService } from '../../../core/services/recipe.service';
import { ToastService } from '../../../core/services/toast.service';
import { ToastContainerComponent } from '../../../shared/components/toast-container/toast-container.component';
import { AdminComplaintService } from '../admin-complaint.service';

// /admin/reports/:id: the report and the reported recipe
@Component({
  selector: 'app-admin-report-details',
  imports: [DatePipe, RouterLink, ToastContainerComponent],
  templateUrl: './admin-report-details.component.html',
})
export class AdminReportDetailsComponent {
  private readonly api = inject(AdminComplaintService);
  private readonly recipes = inject(RecipeService);
  private readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));

  protected readonly statusLabels = COMPLAINT_STATUS_LABELS;
  protected readonly reasonLabel = complaintReasonLabel;
  protected readonly fileUrl = fileUrl;

  protected readonly report = signal<Complaint | null>(null);
  protected readonly recipe = signal<RecipeDetails | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly recipeError = signal<string | null>(null);

  private readonly toasts = inject(ToastService);
  protected readonly decision = signal<'accept' | 'reject' | null>(null);
  protected readonly saving = signal(false);
  protected readonly removeContent = signal(false);
  protected readonly rejectReason = signal('');

  constructor() {
    this.load();
  }

  protected load(): void {
    this.error.set(null);
    this.recipeError.set(null);
    this.api.get(this.id).subscribe({
      next: (report) => {
        this.report.set(report);
        if (report.type === 'RECIPE' && report.targetExists) this.loadRecipe(report.targetId);
        else this.recipe.set(null);
      },
      error: (err) => this.error.set(apiErrorMessage(err, 'Could not load the report.')),
    });
  }

  protected open(decision: 'accept' | 'reject'): void {
    this.removeContent.set(false);
    this.rejectReason.set('');
    this.decision.set(decision);
  }

  protected close(): void {
    if (!this.saving()) this.decision.set(null);
  }

  protected confirmDecision(): void {
    const decision = this.decision();
    if (!decision || this.saving()) return;
    const reason = this.rejectReason().trim();
    if (decision === 'reject' && !reason) return;
    const request = decision === 'accept' ? this.api.accept(this.id, this.removeContent()) : this.api.reject(this.id, reason);
    this.saving.set(true);
    request.pipe(finalize(() => this.saving.set(false))).subscribe({
      next: () => {
        this.decision.set(null);
        this.toasts.success(decision === 'accept' ? 'Report accepted.' : 'Report rejected.');
        this.load();
      },
      error: (err) => {
        // e.g. 409: decided or withdrawn in the meantime
        this.decision.set(null);
        this.toasts.error(apiErrorMessage(err));
        this.load();
      },
    });
  }

  private loadRecipe(id: number): void {
    this.recipes.getById(id).subscribe({
      next: (recipe) => this.recipe.set(recipe),
      error: (err) => this.recipeError.set(apiErrorMessage(err, 'Could not load the reported recipe.')),
    });
  }
}
