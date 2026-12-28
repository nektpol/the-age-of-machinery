package com.TheAgeOfMachinery.persistence;

import com.TheAgeOfMachinery.json.CampaignReloadCompatibility;
import com.TheAgeOfMachinery.json.CampaignStructuralFingerprint;
import com.TheAgeOfMachinery.quest.CampaignAdvancementResult;
import com.TheAgeOfMachinery.quest.CampaignAdvancementService;
import com.TheAgeOfMachinery.quest.CampaignDefinition;
import com.TheAgeOfMachinery.quest.PlayerQuestProgress;
import com.TheAgeOfMachinery.quest.QuestDefinition;
import com.TheAgeOfMachinery.quest.QuestObjective;
import com.TheAgeOfMachinery.quest.QuestProgress;
import com.TheAgeOfMachinery.quest.QuestState;
import com.TheAgeOfMachinery.reward.ExperienceReward;
import com.TheAgeOfMachinery.reward.PlayerRewardInventory;
import com.TheAgeOfMachinery.reward.QuestRewardDefinition;
import com.TheAgeOfMachinery.reward.RewardClaimResult;
import com.TheAgeOfMachinery.sync.CampaignCapacity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.TheAgeOfMachinery.persistence.ReleaseStorageRegression.check;

public final class CampaignReleaseRegression
{
    private static final String FIRST = "tam:first";
    private static final String SECOND = "tam:second";

    public static void main(String[] args) throws Exception
    {
        ReleaseStorageRegression.main(args);
        CampaignDefinition campaign = campaign("Original", 2, 10);
        CampaignCapacity.requireFits(campaign);
        reject(() -> CampaignCapacity.requireFits(campaign("x".repeat(8193), 2, 10)));
        CampaignDefinition textOnly = campaign("Changed text", 2, 10);
        CampaignReloadCompatibility.requireCompatible(campaign, textOnly);
        String fingerprint = CampaignStructuralFingerprint.of(campaign);
        check(fingerprint.equals(CampaignStructuralFingerprint.of(textOnly)), "presentation excluded");
        check(!fingerprint.equals(CampaignStructuralFingerprint.of(campaign("Original", 3, 10))), "quantity protected");
        check(!fingerprint.equals(CampaignStructuralFingerprint.of(campaign("Original", 2, 11))), "reward protected");
        check(!fingerprint.equals(CampaignStructuralFingerprint.of(new CampaignDefinition(campaign.quests().reversed()))), "order protected");
        check(!fingerprint.equals(CampaignStructuralFingerprint.of(new CampaignDefinition(List.of(campaign.quests().getFirst())))), "removed quest protected");

        List<QuestRewardDefinition> large = java.util.stream.IntStream.range(0, 100).mapToObj(index -> new QuestRewardDefinition(new QuestDefinition("tam:big_" + index, "Big", "x".repeat(6000), List.of(new QuestObjective("require", "Collect", 1, false))), List.of(), Map.of())).toList();
        reject(() -> CampaignCapacity.requireFits(new CampaignDefinition(large)));

        CampaignSavedData data = new CampaignSavedData();
        CampaignAdvancementService advancement = new CampaignAdvancementService(data);
        campaign.quests().forEach(advancement::registerQuest);
        UUID playerId = UUID.randomUUID();
        check(advancement.startFirstQuest(playerId), "first quest starts");
        data.validateCampaignProgress(campaign);
        advancement.addObjectiveProgress(playerId, "required", 2);
        advancement.addObjectiveProgress(playerId, "bonus", 1);
        check(advancement.advanceQuest(playerId) == CampaignAdvancementResult.NEXT_QUEST_STARTED, "actual advancement");
        data.validateCampaignProgress(campaign);
        check(data.executeRewardClaim(playerId, FIRST, "main", ignored -> true) == RewardClaimResult.SUCCESS, "actual claim");
        data.validateCampaignProgress(textOnly);
        reject(() -> data.validateCampaignProgress(campaign("Original", 3, 10)));
        reject(() -> data.validateCampaignProgress(campaign("Original", 2, 11)));

        QuestProgress unknown = QuestProgress.restore(FIRST, QuestState.ACTIVE, Map.of("unknown", 1));
        PlayerQuestProgress badObjectives = PlayerQuestProgress.restore(playerId, Map.of(FIRST, unknown));
        reject(() -> CampaignProgressCompatibility.validate(playerId, badObjectives, null, campaign));
        QuestProgress late = QuestProgress.restore(SECOND, QuestState.ACTIVE, Map.of());
        PlayerQuestProgress gap = PlayerQuestProgress.restore(playerId, Map.of(SECOND, late));
        reject(() -> CampaignProgressCompatibility.validate(playerId, gap, null, campaign));

        PlayerQuestProgress firstActive = new PlayerQuestProgress(playerId);
        firstActive.activateQuest(campaign.quests().getFirst().quest());
        PlayerRewardInventory premature = new PlayerRewardInventory(playerId);
        premature.unlockRewards(FIRST, List.of(new ExperienceReward("main", 10)));
        reject(() -> CampaignProgressCompatibility.validate(playerId, firstActive, premature, campaign));
        QuestProgress overCap = QuestProgress.restore(FIRST, QuestState.ACTIVE, Map.of("required", 3));
        check(!overCap.addProgress(campaign.quests().getFirst().quest().objectives().getFirst(), 1), "progress cannot shrink on invalid definition");
        reject(() -> CampaignProgressCompatibility.validate(playerId, PlayerQuestProgress.restore(playerId, Map.of(FIRST, overCap)), null, campaign));

        CompoundTag invalid = new CompoundTag();
        ListTag wrongType = new ListTag();
        wrongType.add(StringTag.valueOf("not-a-compound"));
        invalid.put("Players", wrongType);
        reject(() -> CampaignSavedData.compoundList(invalid, "Players"));

        verifyAppendProgress(campaign);
        System.out.println("PASS: structural fingerprints, snapshot capacity, compatible text, ordered history, actual advancement/claim entitlement validation, orphan/overcap rejection, malformed saved lists and append-only player resumption.");
    }

    private static void verifyAppendProgress(CampaignDefinition original)
    {
        var third = new QuestRewardDefinition(new QuestDefinition("tam:third", "New chapter", "New chapter", List.of(new QuestObjective("next", "Next", 1, false))), List.of(), Map.of());
        CampaignDefinition extended = new CampaignDefinition(List.of(original.quests().get(0), original.quests().get(1), third));
        check(CampaignStructuralFingerprint.prefixes(extended).get(1).equals(CampaignStructuralFingerprint.of(original)), "Old fingerprint cannot be matched against the exact prefix.");

        CampaignSavedData data = new CampaignSavedData();
        CampaignAdvancementService advancement = new CampaignAdvancementService(data);
        original.quests().forEach(advancement::registerQuest);
        UUID active = UUID.randomUUID(), completed = UUID.randomUUID();
        check(advancement.startFirstQuest(active) && advancement.startFirstQuest(completed), "Append regression players failed initialization.");
        advancement.addObjectiveProgress(active, "required", 1);
        advancement.addObjectiveProgress(completed, "required", 2);
        check(advancement.advanceQuest(completed) == CampaignAdvancementResult.NEXT_QUEST_STARTED, "Append regression first quest failed.");
        check(data.executeRewardClaim(completed, FIRST, "main", ignored -> true) == RewardClaimResult.SUCCESS, "Append regression reward claim failed.");
        advancement.addObjectiveProgress(completed, "finish", 1);
        check(advancement.advanceQuest(completed) == CampaignAdvancementResult.CAMPAIGN_COMPLETED, "Append regression campaign did not finish.");
        var before = data.getPlayerRewardInventory(completed).orElseThrow().getRewardGroupsSnapshot();
        var activeBefore = data.getPlayerQuestProgress(active).orElseThrow().getQuestProgress(FIRST).orElseThrow().getObjectiveProgressSnapshot();
        long revision = data.getPlayerRevision(active);
        reject(() -> data.prepareCampaignProgress(extended, 3, Set.of()));

        data.prepareCampaignProgress(extended, 2, Set.of());
        check(!data.getPlayerQuestProgress(completed).orElseThrow().hasActiveQuest(), "Staging prematurely changed player.");
        // Simulate reopening after the lock is committed but before the staged SavedData is written.
        Runnable recovered = data.prepareCampaignProgress(extended, 3, Set.of(2));
        recovered.run();
        check(data.getPlayerQuestProgress(completed).orElseThrow().getActiveQuestId().equals("tam:third"), "Finished player did not resume at first appended quest.");
        check(data.getPlayerRewardInventory(completed).orElseThrow().getRewardGroupsSnapshot().equals(before), "Append changed earned or claimed rewards.");
        check(data.getPlayerRevision(active) == revision && data.getPlayerQuestProgress(active).orElseThrow().getQuestProgress(FIRST).orElseThrow().getObjectiveProgressSnapshot().equals(activeBefore), "Append modified active player.");
        data.validateCampaignProgress(extended);
        long resumedRevision = data.getPlayerRevision(completed);
        data.prepareCampaignProgress(extended, 3, Set.of(2)).run();
        check(data.getPlayerRevision(completed) == resumedRevision, "Reopen replayed an already resumed quest.");
    }

    private static CampaignDefinition campaign(String title, int quantity, int reward)
    {
        QuestObjective required = new QuestObjective("required", title, quantity, false);
        QuestObjective bonus = new QuestObjective("bonus", title, 2, true);
        QuestRewardDefinition first = new QuestRewardDefinition(new QuestDefinition(FIRST, title, title, List.of(required, bonus)), List.of(new ExperienceReward("main", reward)), Map.of("bonus", List.of(new ExperienceReward("extra", 3))));
        QuestRewardDefinition second = new QuestRewardDefinition(new QuestDefinition(SECOND, title, title, List.of(new QuestObjective("finish", title, 1, false))), List.of(), Map.of());
        return new CampaignDefinition(List.of(first, second));
    }

    private static void reject(Runnable action)
    {
        try
        {
            action.run();
        }
        catch (IllegalArgumentException | IllegalStateException expected)
        {
            return;
        }

        throw new AssertionError("Incompatible campaign data was accepted.");
    }
}
