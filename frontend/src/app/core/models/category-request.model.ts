export type CategoryRequestStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'ALTERNATIVE_PROPOSED';

// GET /api/ingredients
export interface IngredientOption {
  id: number;
  name: string;
  categoryName: string;
}

// POST /api/users/me/category-requests
export interface CreateCategoryRequest {
  ingredientId: number;
  suggestedCategoryName: string;
  explanation: string | null;
}

export interface CategoryRequest {
  id: number;
  authorUsername: string;
  ingredientId: number;
  ingredientName: string;
  currentCategoryName: string; // the ingredient's category right now
  suggestedCategoryName: string;
  explanation: string | null;
  status: CategoryRequestStatus;
  createdAt: string;
  decidedAt: string | null;
  proposedCategoryName: string | null; // only for ALTERNATIVE_PROPOSED
}

export const CATEGORY_NAME_MAX_LENGTH = 100;
export const EXPLANATION_MAX_LENGTH = 1000;

export const CATEGORY_REQUEST_STATUS_LABELS: Record<CategoryRequestStatus, string> = {
  PENDING: 'Pending',
  ACCEPTED: 'Accepted',
  REJECTED: 'Rejected',
  ALTERNATIVE_PROPOSED: 'Other category chosen',
};
