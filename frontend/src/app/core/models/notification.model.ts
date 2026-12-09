export type NotificationType =
  | 'COMPLAINT_SUBMITTED'
  | 'COMPLAINT_DECISION'
  | 'CATEGORY_REQUEST_SUBMITTED'
  | 'CATEGORY_REQUEST_DECISION'
  | 'INGREDIENT_EXPIRING'
  | 'SHOPPING_REMINDER';

// "AppNotification" so it does not clash with the browser's built-in Notification
export interface AppNotification {
  id: number;
  type: NotificationType;
  message: string;
  createdAt: string;
  read: boolean;
  targetId: number | null; // what it is about, depends on type
}
