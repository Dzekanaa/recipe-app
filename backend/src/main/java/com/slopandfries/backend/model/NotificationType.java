package com.slopandfries.backend.model;

// The type decides what Notification.targetId points to.
public enum NotificationType {
    COMPLAINT_SUBMITTED,
    COMPLAINT_DECISION,
    CATEGORY_REQUEST_SUBMITTED,   // to admins, targetId = IngredientCategoryRequest id
    CATEGORY_REQUEST_DECISION,    // to the author, targetId = IngredientCategoryRequest id
    INGREDIENT_EXPIRING,
    SHOPPING_REMINDER
}
