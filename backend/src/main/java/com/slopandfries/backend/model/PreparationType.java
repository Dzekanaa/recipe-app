package com.slopandfries.backend.model;

public enum PreparationType {
    COOK,
    BAKE,
    FRY,
    STEW,
    GRILL,
    BREADED_FRY,
    STEAM,
    NO_HEAT,
    OTHER;

    // Every heat treatment needs a duration. NO_HEAT (mixing, chilling, serving...) and OTHER may have none.
    // The frontend has the same rule (recipe.model.ts -> requiresDuration).
    public boolean requiresDuration() {
        return this != NO_HEAT && this != OTHER;
    }
}
