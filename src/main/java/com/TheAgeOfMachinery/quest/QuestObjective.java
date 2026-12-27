
package com.TheAgeOfMachinery.quest;

import java.util.List;
import java.util.Objects;

public record QuestObjective(String id, String description, int requiredAmount, boolean optional, ObjectiveTrigger trigger, List<QuestIngredient> ingredients, List<String> hints)
{
    public QuestObjective 
    {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Objective ID cannot be empty.");
        if (description == null || description.isBlank()) throw new IllegalArgumentException("Objective description cannot be empty.");
        if (requiredAmount <= 0) throw new IllegalArgumentException("Required amount must be positive.");
        Objects.requireNonNull(trigger, "Objective trigger cannot be null.");
        if (trigger.type() == ObjectiveTriggerType.KINETIC_ACTIVE && requiredAmount != 1) throw new IllegalArgumentException("Kinetic objectives must require exactly one successful activation.");
        Objects.requireNonNull(ingredients, "Objective ingredients cannot be null.");
        ingredients = List.copyOf(ingredients);
        hints = List.copyOf(hints);
        if (!hints.isEmpty() && hints.size() != 3) throw new IllegalArgumentException("Hints must contain exactly three levels.");

        for (String hint : hints)
        {
            if (hint.isBlank() || hint.length() > 512) throw new IllegalArgumentException("Hint text must contain 1–512 characters.");
        }
    }
    
    public QuestObjective(String id, String description, int requiredAmount, boolean optional, ObjectiveTrigger trigger, List<QuestIngredient> ingredients)
    {
        this(id, description, requiredAmount, optional, trigger, ingredients, List.of());
    }

    public QuestObjective(String id, String description, int requiredAmount, boolean optional)
    {
        this(id, description, requiredAmount, optional, ObjectiveTrigger.manual(), List.of());
    }

    public QuestObjective(String id, String description, int requiredAmount, boolean optional, ObjectiveTrigger trigger)
    {
        this(id, description, requiredAmount, optional, trigger, List.of());
    }


}
