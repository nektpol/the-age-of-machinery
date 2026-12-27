package com.TheAgeOfMachinery.runtime;

import com.TheAgeOfMachinery.persistence.CampaignSavedData;
import com.TheAgeOfMachinery.quest.CampaignAdvancementService;
import com.TheAgeOfMachinery.quest.ObjectiveProgressChange;
import com.TheAgeOfMachinery.quest.PlayerQuestProgress;
import com.TheAgeOfMachinery.quest.QuestDefinition;
import com.TheAgeOfMachinery.quest.QuestObjective;
import com.TheAgeOfMachinery.reward.QuestRewardDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CampaignProgressFeedbackRegression
{
    private static final String QUEST = "test:workshop";
    private static final String MAIN = "gather";
    private static final String OPTIONAL = "bonus";

    public static void main(String[] arguments)
    {
        verifyPolicy();
        verifyCommittedChanges();

        System.out.println("PASS: completion-only feedback, partial and capped progress, mandatory/optional completion, failed commits, duplicate rejection and independent player progress.");
    }

    private static void verifyPolicy()
    {
        require(CampaignProgressFeedback.completionMessage(new ObjectiveProgressChange(QUEST, MAIN, "Gather stone", false, 0, 1, 16)).isEmpty(), "Partial progress produced chat.");
        require(CampaignProgressFeedback.completionMessage(new ObjectiveProgressChange(QUEST, MAIN, "Gather stone", false, 15, 16, 16)).orElseThrow().equals("Quest objective completed: Gather stone"), "Mandatory completion feedback missing.");
        require(CampaignProgressFeedback.completionMessage(new ObjectiveProgressChange(QUEST, OPTIONAL, "Collect logs", true, 0, 8, 8)).orElseThrow().equals("Optional objective completed: Collect logs"), "Optional completion feedback missing.");
    }

    private static void verifyCommittedChanges()
    {
        RejectOnceSavedData data = new RejectOnceSavedData();
        CampaignAdvancementService service = new CampaignAdvancementService(data);
        QuestDefinition quest = new QuestDefinition(QUEST, "Workshop", "Description", List.of(new QuestObjective(MAIN, "Gather stone", 16, false), new QuestObjective(OPTIONAL, "Collect logs", 8, true)));
        service.registerQuest(new QuestRewardDefinition(quest, List.of(), Map.of()));
        service.registerQuest(new QuestRewardDefinition(new QuestDefinition("test:future", "Future quest", "Hidden", List.of(new QuestObjective("future", "Hidden objective", 1, false))), List.of(), Map.of()));
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        require(service.startFirstQuest(owner) && service.startFirstQuest(other), "Fixture was not initialized.");

        List<String> messages = new ArrayList<>();
        long initialRevision = data.getPlayerRevision(owner);

        for (int i = 0; i < 15; i++)
        {
            var change = service.addObjectiveProgressWithResult(owner, MAIN, 1).orElseThrow();
            require(change.previousAmount() == i && change.currentAmount() == i + 1, "Incorrect committed increment.");
            record(change, messages);
        }

        require(messages.isEmpty(), "Partial increments flooded chat.");
        require(data.getPlayerRevision(owner) == initialRevision + 15, "Partial progress stopped committing.");
        require(amount(data, owner, MAIN) == 15 && amount(data, other, MAIN) == 0, "One player's progress affected another.");

        data.rejectNext = true;
        require(service.addObjectiveProgressWithResult(owner, MAIN, 1).isEmpty(), "Rejected commit returned a notification event.");
        require(amount(data, owner, MAIN) == 15 && data.getPlayerRevision(owner) == initialRevision + 15, "Rejected commit changed authoritative state.");
        require(messages.isEmpty(), "Rejected commit emitted feedback.");

        var completion = service.addObjectiveProgressWithResult(owner, MAIN, Integer.MAX_VALUE).orElseThrow();
        require(completion.previousAmount() == 15 && completion.currentAmount() == 16 && completion.completedNow(), "Oversized batch did not produce exactly one completion edge.");
        record(completion, messages);

        for (int i = 0; i < 20; i++)
        {
            require(service.addObjectiveProgressWithResult(owner, MAIN, 1).isEmpty(), "Already completed objective emitted another change.");
        }

        require(service.addObjectiveProgressWithResult(owner, "future", 1).isEmpty(), "Future objective generated progress or feedback.");
        require(service.addObjectiveProgressWithResult(owner, OPTIONAL, 0).isEmpty(), "Zero progress generated feedback.");
        require(service.addObjectiveProgressWithResult(owner, OPTIONAL, -1).isEmpty(), "Negative progress generated feedback.");
        require(service.getActiveQuestDefinition(owner).orElseThrow().id().equals(QUEST), "Objective completion automatically advanced the quest.");

        var optional = service.addObjectiveProgressWithResult(owner, OPTIONAL, 8).orElseThrow();
        record(optional, messages);
        require(messages.equals(List.of("Quest objective completed: Gather stone", "Optional objective completed: Collect logs")), "Incorrect number or wording of completion messages.");
        require(data.getPlayerRevision(owner) == initialRevision + 17, "Unchanged objective generated a revision.");

        List<String> otherMessages = new ArrayList<>();
        record(service.addObjectiveProgressWithResult(other, MAIN, 16).orElseThrow(), otherMessages);
        require(otherMessages.size() == 1 && messages.size() == 2, "Player completion feedback was not isolated.");

        // A new service using the already persisted progress (as after a definition reload) does not replay feedback.
        CampaignAdvancementService replacement = new CampaignAdvancementService(data);
        replacement.registerQuest(new QuestRewardDefinition(quest, List.of(), Map.of()));
        require(replacement.addObjectiveProgressWithResult(owner, MAIN, 1).isEmpty(), "Existing completion replayed after service replacement.");
        require(replacement.addObjectiveProgressWithResult(owner, OPTIONAL, 1).isEmpty(), "Existing optional completion replayed after service replacement.");
    }

    private static int amount(CampaignSavedData data, UUID playerId, String objectiveId)
    {
        return data.getPlayerQuestProgress(playerId).orElseThrow().getActiveQuestProgress().orElseThrow().getObjectiveProgress(objectiveId);
    }

    private static void record(ObjectiveProgressChange change, List<String> messages)
    {
        CampaignProgressFeedback.completionMessage(change).ifPresent(messages::add);
    }

    private static void require(boolean condition, String message)
    {
        if (!condition) throw new AssertionError(message);
    }

    private static final class RejectOnceSavedData extends CampaignSavedData
    {
        private boolean rejectNext;

        @Override
        public boolean tryStorePlayerQuestProgress(UUID playerId, long expectedRevision, PlayerQuestProgress progress)
        {
            if (!rejectNext) return super.tryStorePlayerQuestProgress(playerId, expectedRevision, progress);

            rejectNext = false;
            return false;
        }
    }
}
