package com.TheAgeOfMachinery.create.workshop;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Objects;

public final class WorkshopRegistrarItem extends Item
{
    public WorkshopRegistrarItem(Properties properties)
    {
        super(properties);
    }

    // Consume this tool's block interaction before the block opens its own UI.
    @Override
    public @Nonnull InteractionResult onItemUseFirst(@Nonnull ItemStack stack, @Nonnull UseOnContext context)
    {
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (!(context.getPlayer() instanceof ServerPlayer player) || player.isSpectator()) return InteractionResult.FAIL;
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResult.FAIL;

        player.getCooldowns().addCooldown(this, 10);
        if (player.isShiftKeyDown()) WorkshopInteractions.selectCorner(player, context.getClickedPos());
        else WorkshopInteractions.interact(player, context.getClickedPos());
        return InteractionResult.CONSUME;
    }

    @Override
    public @Nonnull InteractionResultHolder<ItemStack> use(@Nonnull Level level, @Nonnull Player player, @Nonnull InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return Objects.requireNonNull(InteractionResultHolder.success(stack));
        if (!(player instanceof ServerPlayer serverPlayer) || player.isSpectator() || player.getCooldowns().isOnCooldown(this)) return Objects.requireNonNull(InteractionResultHolder.fail(stack));

        player.getCooldowns().addCooldown(this, 20);
        if (player.isShiftKeyDown()) WorkshopInteractions.toggleRegistration(serverPlayer);
        else WorkshopInteractions.interact(serverPlayer, serverPlayer.blockPosition());
        return Objects.requireNonNull(InteractionResultHolder.consume(stack));
    }

    @Override
    public void appendHoverText(@Nonnull ItemStack stack, @Nonnull TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag)
    {
        tooltip.add(Objects.requireNonNull(Component.translatable("item.theageofmachinery.workshop_registrar.select")));
        tooltip.add(Objects.requireNonNull(Component.translatable("item.theageofmachinery.workshop_registrar.join")));
        tooltip.add(Objects.requireNonNull(Component.translatable("item.theageofmachinery.workshop_registrar.manage")));
    }
}
