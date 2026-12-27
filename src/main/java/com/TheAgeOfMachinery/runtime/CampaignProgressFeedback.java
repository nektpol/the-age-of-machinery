package com.TheAgeOfMachinery.runtime;

import com.TheAgeOfMachinery.quest.ObjectiveProgressChange;

import java.util.Optional;

public final class CampaignProgressFeedback
{
    private CampaignProgressFeedback()
    {
    }

    // Ordinary progress is visible in the synchronized view, not in chat.
    public static Optional<String> completionMessage(ObjectiveProgressChange change)
    {
        if (!change.completedNow()) return Optional.empty();

        String label = change.optional() ? "Optional objective completed: " : "Quest objective completed: ";
        return Optional.of(label + change.description());
    }
}
