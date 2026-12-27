package com.TheAgeOfMachinery.runtime;

import com.TheAgeOfMachinery.quest.ObjectiveProgressChange;

import java.util.Optional;

public final class CampaignProgressFeedback
{
    private CampaignProgressFeedback()
    {
    }

    // Shared wording for a committed completion transition; ordinary progress stays in the synchronized view.
    public static Optional<String> completionMessage(ObjectiveProgressChange change)
    {
        if (!change.completedNow()) return Optional.empty();

        return Optional.of(completionLabel(change.optional()) + ": " + change.description());
    }

    public static String completionLabel(boolean optional)
    {
        return optional ? "Optional objective completed" : "Quest objective completed";
    }
}
