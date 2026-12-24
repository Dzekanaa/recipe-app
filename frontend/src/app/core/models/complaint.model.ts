// "Complaint" on the backend is called "report" in the user interface.
export type ComplaintStatus = 'NEW' | 'ACCEPTED' | 'REJECTED' | 'WITHDRAWN';
export type ComplaintType = 'RECIPE' | 'RECIPE_COMMENT';
export type ComplaintReason =
  | 'INAPPROPRIATE_CONTENT'
  | 'UNSAFE_INSTRUCTIONS'
  | 'FALSE_INFORMATION'
  | 'SPAM'
  | 'COPYRIGHT'
  | 'OTHER';

// POST /api/users/me/complaints
export interface CreateComplaintRequest {
  type: ComplaintType;
  targetId: number;
  reason: ComplaintReason;
  explanation: string | null;
  imageReported: boolean;
}

export interface Complaint {
  id: number;
  reporterUsername: string;
  type: ComplaintType;
  targetId: number;
  targetTitle: string;
  targetExists: boolean; // false if the content was deleted in the meantime
  reason: ComplaintReason;
  explanation: string | null;
  imageReported: boolean;
  status: ComplaintStatus;
  createdAt: string;
  statusChangedAt: string | null; // null while NEW
  decisionReason: string | null; // only for rejected reports
}

export const COMPLAINT_EXPLANATION_MAX_LENGTH = 1000;

export const COMPLAINT_REASONS: readonly { value: ComplaintReason; label: string }[] = [
  { value: 'INAPPROPRIATE_CONTENT', label: 'Offensive or inappropriate content' },
  { value: 'UNSAFE_INSTRUCTIONS', label: 'Unsafe or harmful instructions' },
  { value: 'FALSE_INFORMATION', label: 'False or misleading information' },
  { value: 'SPAM', label: 'Spam or advertising' },
  { value: 'COPYRIGHT', label: 'Copied without permission' },
  { value: 'OTHER', label: 'Other' },
];

export const COMPLAINT_STATUS_LABELS: Record<ComplaintStatus, string> = {
  NEW: 'New',
  ACCEPTED: 'Accepted',
  REJECTED: 'Rejected',
  WITHDRAWN: 'Withdrawn',
};

export function complaintReasonLabel(reason: ComplaintReason): string {
  return COMPLAINT_REASONS.find((r) => r.value === reason)?.label ?? reason;
}
