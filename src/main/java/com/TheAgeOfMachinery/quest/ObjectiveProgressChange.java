package com.TheAgeOfMachinery.quest;

import java.util.Objects;

// Read-only description of one successfully committed increment.
public record ObjectiveProgressChange(String questId, String objectiveId, String description, boolean optional, int previousAmount, int currentAmount, int requiredAmount)
{
    public ObjectiveProgressChange
    {
        Objects.requireNonNull(questId);
        Objects.requireNonNull(objectiveId);
        Objects.requireNonNull(description);
        if (previousAmount < 0 || currentAmount <= previousAmount || currentAmount > requiredAmount) throw new IllegalArgumentException("Invalid objective progress change.");
    }

    public boolean completedNow()
    {
        return previousAmount < requiredAmount && currentAmount == requiredAmount;
    }
}
