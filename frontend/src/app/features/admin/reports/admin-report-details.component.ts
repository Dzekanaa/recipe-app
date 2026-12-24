import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { apiErrorMessage, fileUrl } from '../../../core/api';
import {
  Complaint,
  COMPLAINT_STATUS_LABELS,
  complaintReasonLabel,
} from '../../../core/models/complaint.model';
import { RecipeDetails } from '../../../core/models/recipe.model';
import { RecipeService } from '../../../core/services/recipe.service';
import { AdminComplaintService } from '../admin-complaint.service';

// /admin/reports/:id: the report and the reported recipe
@Component({
  selector: 'app-admin-report-details',
  imports: [DatePipe, RouterLink],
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

  private loadRecipe(id: number): void {
    this.recipes.getById(id).subscribe({
      next: (recipe) => this.recipe.set(recipe),
      error: (err) => this.recipeError.set(apiErrorMessage(err, 'Could not load the reported recipe.')),
    });
  }
}
