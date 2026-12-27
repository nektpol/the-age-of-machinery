package com.TheAgeOfMachinery.sync.client.journal;

import com.TheAgeOfMachinery.sync.CampaignActionPayload;
import com.TheAgeOfMachinery.sync.CampaignActionResult;
import com.TheAgeOfMachinery.sync.ClientCampaignState;
import com.TheAgeOfMachinery.sync.PlayerCampaignPayload;
import com.TheAgeOfMachinery.sync.PlayerCampaignView;
import com.TheAgeOfMachinery.sync.client.ClientCampaignActions;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class QuestJournalScreen extends Screen
{
    private static final int PANEL = 0xFF20252A;
    private static final int CONTENT = 0xFF161A1E;
    private static final int BORDER = 0xFF515961;
    private static final int ACCENT = 0xFFC99259;
    private static final int TEXT = 0xFFE9E6DF;
    private static final int MUTED = 0xFFB3B7BC;
    private static final int COMPLETE = 0xFF79C99B;

    private record LayoutRow(JournalContent.Row row, List<FormattedCharSequence> lines, int offset, int height)
    {
    }

    private record ClaimControl(Button button, JournalContent.Reward row)
    {
    }

    private record HintControl(Button button, JournalContent.Hint row)
    {
    }

    private final List<HintControl> hintControls = new ArrayList<>();
    private final Map<JournalContent.Tab, Button> tabs = new EnumMap<>(JournalContent.Tab.class);
    private final List<LayoutRow> layout = new ArrayList<>();
    private final List<ClaimControl> claims = new ArrayList<>();
    private JournalContent.Tab tab = JournalContent.Tab.ACTIVE;
    private PlayerCampaignPayload displayed;
    private Button advance;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int contentX;
    private int contentY;
    private int contentRight;
    private int contentBottom;
    private int contentHeight;
    private int scroll;
    private String localMessage = "";

    public QuestJournalScreen()
    {
        super(Objects.requireNonNull(Component.translatable("screen.theageofmachinery.journal")));
    }

    @Override
    protected void init()
    {
        panelWidth = Math.min(540, Math.max(1, width - 16));
        panelHeight = Math.min(340, Math.max(1, height - 12));
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        contentX = panelX + 10;
        contentY = panelY + 53;
        contentRight = panelX + panelWidth - 14;
        contentBottom = Math.max(contentY + 1, panelY + panelHeight - 40);

        tabs.clear();
        claims.clear();
        hintControls.clear();

        int tabWidth = Math.max(1, (panelWidth - 28) / 3);
        addTab(JournalContent.Tab.ACTIVE, "Active quest", contentX, tabWidth);
        addTab(JournalContent.Tab.HISTORY, "History", contentX + tabWidth + 4, tabWidth);
        addTab(JournalContent.Tab.REWARDS, "Rewards", contentX + (tabWidth + 4) * 2, tabWidth);

        advance = addRenderableWidget(Button.builder(label("Advance quest"), button -> advanceQuest()).bounds(contentX, panelY + panelHeight - 25, 100, 20).build());
        addRenderableWidget(Button.builder(label("Close"), button -> onClose()).bounds(panelX + panelWidth - 66, panelY + panelHeight - 25, 56, 20).build());

        displayed = ClientCampaignState.snapshot().orElse(null);
        rebuildLayout();
    }

    private void addTab(JournalContent.Tab target, String name, int x, int w)
    {
        Button button = addRenderableWidget(Button.builder(label(name), clicked -> select(target)).bounds(x, panelY + 27, w, 20).build());
        tabs.put(target, button);
    }

    private void select(JournalContent.Tab target)
    {
        if (tab == target) return;

        tab = target;
        scroll = 0;
        localMessage = "";
        rebuildLayout();
    }

    @Override
    public void tick()
    {
        refreshSnapshot();
        updateControls();
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }

    private void refreshSnapshot()
    {
        var next = ClientCampaignState.snapshot().orElse(null);
        if (next == displayed) return;

        var previous = displayed;
        displayed = next;
        localMessage = "";

        if (previous != null && next != null)
        {
            var before = previous.view();
            var after = next.view();

            boolean sameContent = switch (tab)
            {
                case ACTIVE -> before.activeQuest().equals(after.activeQuest()) && before.campaignComplete() == after.campaignComplete() && before.initialized() == after.initialized();
                case HISTORY -> before.history().equals(after.history());
                case REWARDS -> before.rewards().equals(after.rewards());
            };

            if (sameContent) return;
            if (tab == JournalContent.Tab.ACTIVE && !before.activeQuest().map(PlayerCampaignView.ActiveQuest::id).equals(after.activeQuest().map(PlayerCampaignView.ActiveQuest::id))) scroll = 0;
        }
        else scroll = 0;

        rebuildLayout();
    }

    private void rebuildLayout()
    {
        layout.clear();
        int offset = 0;
        List<JournalContent.Row> rows = displayed == null
            ? List.of(new JournalContent.Paragraph("Waiting for your campaign state."))
            : JournalContent.rows(displayed.view(), tab);

        for (JournalContent.Row row : rows)
        {
            int reserve = row instanceof JournalContent.Hint ? 104 : row instanceof JournalContent.Reward ? 74 : row instanceof JournalContent.Ingredient ? 10 : 0;
            int textWidth = Math.max(1, contentRight - contentX - reserve);
            List<FormattedCharSequence> lines = font.split(label(rowText(row)), textWidth);
            int textHeight = Math.max(1, lines.size()) * lineSpacing();
            int rowHeight = switch (row)
            {
                case JournalContent.Heading ignored -> textHeight + 9;
                case JournalContent.Objective ignored -> textHeight + 21;
                case JournalContent.Reward ignored -> Math.max(22, textHeight + 4);
                case JournalContent.Hint ignored -> Math.max(22, textHeight + 4);
                case JournalContent.Ingredient ignored -> textHeight + 3;
                case JournalContent.Paragraph ignored -> textHeight + 6;
            };

            layout.add(new LayoutRow(row, lines, offset, rowHeight));
            offset += rowHeight;
        }

        contentHeight = offset;
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        rebuildRowControls();
    }

    private int lineSpacing()
    {
        return font.lineHeight + 2;
    }

    private String rowText(JournalContent.Row row)
    {
        return switch (row)
        {
            case JournalContent.Heading heading -> heading.text();
            case JournalContent.Paragraph paragraph -> paragraph.text();
            case JournalContent.Objective entry -> (entry.objective().optional() ? "Optional: " : "") + entry.objective().description();
            case JournalContent.Ingredient entry -> "Requires: " + entry.ingredient().amount() + " x " + (entry.ingredient().tag() ? "Any #" + entry.ingredient().resourceId() : itemName(entry.ingredient().resourceId()));
            case JournalContent.Hint hint -> "Hint " + hint.level() + " of 3";
            case JournalContent.Reward entry -> entry.reward().amount() + (entry.reward().kind() == PlayerCampaignView.RewardKind.EXPERIENCE ? " XP" : " x " + itemName(entry.reward().itemId().orElseThrow()));
        };
    }

    private static String itemName(String id)
    {
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null || !BuiltInRegistries.ITEM.containsKey(location)) return id;

        var item = BuiltInRegistries.ITEM.get(location);
        return item == null ? id : item.getDefaultInstance().getHoverName().getString();
    }

    private int maxScroll()
    {
        return Math.max(0, contentHeight - (contentBottom - contentY));
    }

    private boolean scrollBy(int amount)
    {
        int next = Math.max(0, Math.min(maxScroll(), scroll + amount));
        if (next == scroll) return false;

        scroll = next;
        rebuildRowControls();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount)
    {
        if (mouseX >= contentX && mouseX <= contentRight + 8 && mouseY >= contentY && mouseY < contentBottom && verticalAmount != 0)
        {
            scrollBy((int) Math.round(-verticalAmount * 28));
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers)
    {
        if (keyCode == GLFW.GLFW_KEY_PAGE_UP) return scrollBy(-(contentBottom - contentY));
        if (keyCode == GLFW.GLFW_KEY_PAGE_DOWN) return scrollBy(contentBottom - contentY);
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void rebuildRowControls()
    {
        for (ClaimControl control : claims)
        {
            if (getFocused() == control.button()) setFocused(null);
            removeWidget(control.button());
        }

        claims.clear();

        for (HintControl control : hintControls)
        {
            if (getFocused() == control.button()) setFocused(null);
            removeWidget(control.button());
        }

        hintControls.clear();

        if (tab == JournalContent.Tab.ACTIVE)
        {
            for (LayoutRow entry : layout)
            {
                if (!(entry.row() instanceof JournalContent.Hint hint)) continue;
                int y = contentY + entry.offset() - scroll;
                if (y < contentY || y + 20 > contentBottom) continue;
                String name = switch (hint.level())
                {
                    case 1 -> "Show hint";
                    case 2 -> "More detail";
                    default -> "Show solution";
                };
                Button button = addRenderableWidget(Button.builder(label(name), clicked -> revealHint(hint)).bounds(contentRight - 96, y, 96, 20).build());
                hintControls.add(new HintControl(button, hint));
            }
        }

        if (tab == JournalContent.Tab.REWARDS)
        {
            for (LayoutRow entry : layout)
            {
                if (!(entry.row() instanceof JournalContent.Reward reward)) continue;
                int y = contentY + entry.offset() - scroll;
                if (y < contentY || y + 20 > contentBottom) continue;

                Button button = addRenderableWidget(Button.builder(label(reward.reward().claimed() ? "Claimed" : "Claim"), clicked -> claimReward(reward)).bounds(contentRight - 66, y, 66, 20).build());
                claims.add(new ClaimControl(button, reward));
            }
        }

        updateControls();
    }

    private void updateControls()
    {
        boolean ready = displayed != null && ClientCampaignState.actionState() == ClientCampaignState.ActionState.READY && ClientCampaignState.snapshot().orElse(null) == displayed;

        for (var entry : tabs.entrySet())
        {
            entry.getValue().active = entry.getKey() != tab;
        }

        if (advance != null)
        {
            advance.visible = tab == JournalContent.Tab.ACTIVE;
            advance.active = advance.visible && ready && displayed != null && displayed.view().activeQuest().map(PlayerCampaignView.ActiveQuest::canAdvance).orElse(false);
        }

        for (HintControl control : hintControls)
        {
            control.button().active = ready && displayed != null && JournalContent.canRevealHint(displayed.view(), control.row());
        }

        for (ClaimControl control : claims)
        {
            var row = control.row();
            control.button().active = ready && displayed != null && JournalContent.canClaim(displayed.view(), row.questId(), row.reward().id());
        }
    }

    private void advanceQuest()
    {
        var current = displayed;
        if (current == null || current.view().activeQuest().isEmpty()) return;
        String questId = current.view().activeQuest().get().id();
        if (!JournalContent.canAdvance(current.view(), questId)) return;

        send(current, CampaignActionPayload.Action.ADVANCE, questId, "");
    }

    private void claimReward(JournalContent.Reward row)
    {
        var current = displayed;
        if (current == null || !JournalContent.canClaim(current.view(), row.questId(), row.reward().id())) return;

        send(current, CampaignActionPayload.Action.CLAIM, row.questId(), row.reward().id());
    }

    private void revealHint(JournalContent.Hint hint)
    {
        var current = displayed;
        if (current == null || !JournalContent.canRevealHint(current.view(), hint)) return;

        reportSend(ClientCampaignActions.revealHint(current, hint.questId(), hint.objectiveId(), hint.level()));
    }

    private void send(PlayerCampaignPayload current, CampaignActionPayload.Action action, String questId, String rewardId)
    {
        reportSend(ClientCampaignActions.send(current, action, questId, rewardId));
    }

    private void reportSend(ClientCampaignActions.SendResult result)
    {
        localMessage = switch (result)
        {
            case SENT -> "";
            case NOT_READY -> "Wait for the server to finish the current update.";
            case STALE_VIEW -> "Quest state changed; check the journal and try again.";
            case SEND_FAILED -> "Could not send request. Check your connection.";
        };

        updateControls();
    }

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        graphics.fill(0, 0, width, height, 0xB0101114);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, BORDER);
        graphics.fill(panelX + 1, panelY + 1, panelX + panelWidth - 1, panelY + panelHeight - 1, PANEL);
        graphics.fill(panelX + 1, panelY + 1, panelX + panelWidth - 1, panelY + 3, ACCENT);
        graphics.drawString(font, title, contentX, panelY + 10, TEXT, false);

        graphics.fill(contentX - 3, contentY - 3, contentRight + 10, contentBottom + 2, CONTENT);

        graphics.enableScissor(contentX - 1, contentY, contentRight + 1, contentBottom);

        try
        {
            for (LayoutRow entry : layout)
            {
                int y = contentY + entry.offset() - scroll;
                if (y >= contentBottom || y + entry.height() <= contentY) continue;
                renderRow(graphics, entry, y);
            }
        }
        finally
        {
            graphics.disableScissor();
        }

        renderScrollbar(graphics);
        drawStatus(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderRow(GuiGraphics graphics, LayoutRow entry, int y)
    {
        JournalContent.Row row = entry.row();
        int color = row instanceof JournalContent.Heading ? ACCENT : row instanceof JournalContent.Paragraph || row instanceof JournalContent.Ingredient ? MUTED : TEXT;
        int x = contentX + (row instanceof JournalContent.Ingredient ? 10 : 0);

        for (FormattedCharSequence line : entry.lines())
        {
            graphics.drawString(font, line, x, y, color, false);
            y += lineSpacing();
        }

        if (row instanceof JournalContent.Objective item)
        {
            var objective = item.objective();
            String amount = objective.currentAmount() + "/" + objective.requiredAmount();
            int amountX = contentRight - font.width(amount);
            int barRight = Math.max(contentX + 1, amountX - 6);
            int filled = (int) Math.round((barRight - contentX) * ((double) objective.currentAmount() / objective.requiredAmount()));
            graphics.fill(contentX, y + 2, barRight, y + 8, BORDER);
            if (filled > 0) graphics.fill(contentX, y + 2, contentX + filled, y + 8, objective.complete() ? COMPLETE : ACCENT);
            graphics.drawString(font, amount, amountX, y, objective.complete() ? COMPLETE : TEXT, false);
        }
    }

    private void renderScrollbar(GuiGraphics graphics)
    {
        if (maxScroll() <= 0) return;

        int height = contentBottom - contentY;
        int thumb = Math.min(height, Math.max(8, (int) ((long) height * height / contentHeight)));
        int top = contentY + (int) ((long) (height - thumb) * scroll / maxScroll());
        graphics.fill(contentRight + 4, contentY, contentRight + 7, contentBottom, BORDER);
        graphics.fill(contentRight + 4, top, contentRight + 7, top + thumb, ACCENT);
    }

    private void drawStatus(GuiGraphics graphics)
    {
        String status = localMessage.isEmpty() ? statusText() : localMessage;
        int available = Math.max(1, contentRight - contentX);

        if (font.width(status) > available) status = font.plainSubstrByWidth(status, Math.max(0, available - font.width("..."))) + "...";

        graphics.drawString(font, status, contentX, panelY + panelHeight - 36, MUTED, false);
    }

    private String statusText()
    {
        return switch (ClientCampaignState.actionState())
        {
            case DISCONNECTED -> "Disconnected.";
            case WAITING_FOR_SNAPSHOT -> "Waiting for campaign data...";
            case WAITING_FOR_RESULT -> "Waiting for server response...";
            case WAITING_FOR_REVISION -> "Refreshing campaign data...";
            case RECONNECT_REQUIRED -> "Reconnect to refresh your campaign.";
            case READY -> ClientCampaignState.lastResult().map(CampaignActionResult::status).map(QuestJournalScreen::resultText).orElse(tab == JournalContent.Tab.ACTIVE ? "Advance when mandatory objectives are complete." : "");
        };
    }

    private static String resultText(CampaignActionResult.Status status)
    {
        return switch (status)
        {
            case SUCCESS -> "Action completed.";
            case HINT_REVEALED -> "Hint revealed.";
            case STALE_STATE -> "State refreshed; try again.";
            case WRONG_SESSION -> "Reconnect to refresh your campaign.";
            case NO_ACTIVE_QUEST -> "No active quest.";
            case MAIN_OBJECTIVES_INCOMPLETE -> "Complete the mandatory objectives first.";
            case NOT_EARNED -> "Reward not earned.";
            case ALREADY_CLAIMED -> "Reward already claimed.";
            case DELIVERY_FAILED -> "Reward delivery failed. Check your inventory.";
            case REVIEW_REQUIRED -> "Reward delivery needs administrator review. Automatic retry blocked.";
            case IN_PROGRESS -> "Action already in progress.";
            case INVALID_REQUEST, REJECTED -> "Request rejected by the server.";
            case TOO_MANY_REQUESTS -> "Too many requests. Wait and try again.";
        };
    }

    @Nonnull
    private static Component label(String text)
    {
        return Objects.requireNonNull(Component.literal(Objects.requireNonNull(text)));
    }
}
